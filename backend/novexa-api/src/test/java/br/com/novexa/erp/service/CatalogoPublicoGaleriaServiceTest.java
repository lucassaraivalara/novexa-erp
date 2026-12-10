package br.com.novexa.erp.service;

import br.com.novexa.erp.controller.CatalogoPublicoGaleriaController;
import br.com.novexa.erp.entity.EmpresaEntity;
import br.com.novexa.erp.entity.LojaVirtualEntity;
import br.com.novexa.erp.entity.ProdutoEntity;
import br.com.novexa.erp.entity.ProdutoImagemEntity;
import br.com.novexa.erp.entity.PublicacaoProdutoLojaEntity;
import br.com.novexa.erp.repository.LojaVirtualRepository;
import br.com.novexa.erp.repository.ProdutoImagemRepository;
import br.com.novexa.erp.repository.PublicacaoProdutoLojaRepository;
import br.com.novexa.erp.storage.ArquivoStorageService;
import br.com.novexa.erp.storage.ProdutoImagemLinkSigner;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.test.util.ReflectionTestUtils;
import org.springframework.web.server.ResponseStatusException;

import java.time.Clock;
import java.time.Instant;
import java.time.ZoneId;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class CatalogoPublicoGaleriaServiceTest {
    private static final Long EMPRESA_ID = 21L;
    private static final Long PRODUTO_ID = 42L;

    @Mock LojaVirtualRepository lojas;
    @Mock PublicacaoProdutoLojaRepository publicacoes;
    @Mock DisponibilidadeLojaVirtualService disponibilidade;
    @Mock ProdutoImagemRepository imagens;
    @Mock ArquivoStorageService storage;

    @Test
    void respondeSemImagensComEtagEInvalidaCacheAposAlteracao() throws Exception {
        var fixture = preparar("ref-sintetica");
        quandoElegivel(fixture.produto());
        var relogio = new Relogio(Instant.parse("2026-12-10T12:00:00Z"));
        String caminho = caminho(0);
        ProdutoImagemEntity principal = imagem(fixture.produto(), 0, caminho);
        when(imagens.findAllByEmpresaIdAndProduto_IdOrderByPosicaoAsc(EMPRESA_ID, PRODUTO_ID))
                .thenReturn(List.of(), List.of(principal));
        var service = servico(relogio);
        var controller = new CatalogoPublicoGaleriaController(service);

        var vazio = controller.consultar(fixture.publicId(), "ref-sintetica", null);
        assertThat(vazio.getStatusCode().value()).isEqualTo(200);
        assertThat(vazio.getHeaders().getCacheControl()).contains("public", "max-age=60");
        JsonNode corpoVazio = mapper().readTree(vazio.getBody());
        assertThat(corpoVazio.path("productRef").asText()).isEqualTo("ref-sintetica");
        assertThat(corpoVazio.path("primary").isNull()).isTrue();
        assertThat(corpoVazio.path("gallery").isEmpty()).isTrue();
        assertThat(new String(vazio.getBody(), java.nio.charset.StandardCharsets.UTF_8))
                .doesNotContain("produtoId", "empresaId", "objeto_path");

        var naoModificado = controller.consultar(fixture.publicId(), "ref-sintetica",
                vazio.getHeaders().getETag());
        assertThat(naoModificado.getStatusCode().value()).isEqualTo(304);
        verify(publicacoes, times(1)).buscarCatalogoPublicadoPorReferencia(EMPRESA_ID, 13L, "ref-sintetica");

        fixture.produto().setImagemPath(caminho);
        service.invalidarEmpresa(EMPRESA_ID);
        var atualizado = controller.consultar(fixture.publicId(), "ref-sintetica",
                vazio.getHeaders().getETag());
        assertThat(atualizado.getStatusCode().value()).isEqualTo(200);
        assertThat(atualizado.getHeaders().getETag()).isNotEqualTo(vazio.getHeaders().getETag());
        JsonNode corpoAtualizado = mapper().readTree(atualizado.getBody());
        assertThat(corpoAtualizado.path("primary").path("url").asText())
                .contains("/imagens/produtos/21/42");
        assertThat(corpoAtualizado.path("gallery").isEmpty()).isTrue();
        verify(publicacoes, times(2)).buscarCatalogoPublicadoPorReferencia(EMPRESA_ID, 13L, "ref-sintetica");
    }

    @Test
    void devolvePrincipalEComplementaresNaOrdemSemExplicitarChavesDeStorage() throws Exception {
        var fixture = preparar("ref-galeria");
        quandoElegivel(fixture.produto());
        var principal = imagem(fixture.produto(), 0, caminho(0));
        var complementar1 = imagem(fixture.produto(), 1, caminho(1));
        var complementar2 = imagem(fixture.produto(), 2, caminho(2));
        fixture.produto().setImagemPath(principal.getObjetoPath());
        when(imagens.findAllByEmpresaIdAndProduto_IdOrderByPosicaoAsc(EMPRESA_ID, PRODUTO_ID))
                .thenReturn(List.of(principal, complementar1, complementar2));

        var resposta = servico(Clock.systemUTC()).consultar(fixture.publicId(), "ref-galeria");

        JsonNode corpo = mapper().readTree(resposta.corpo());
        assertThat(corpo.path("primary").path("url").asText()).contains("/imagens/produtos/21/42");
        assertThat(corpo.path("gallery").size()).isEqualTo(2);
        assertThat(corpo.path("gallery").get(0).path("position").asInt()).isEqualTo(1);
        assertThat(corpo.path("gallery").get(1).path("position").asInt()).isEqualTo(2);
        assertThat(corpo.path("gallery").get(0).path("url").asText())
                .contains("/imagens/produtos/galeria/" + complementar1.getId());
        assertThat(corpo.path("gallery").get(1).path("url").asText())
                .contains("/imagens/produtos/galeria/" + complementar2.getId());
        assertThat(new String(resposta.corpo(), java.nio.charset.StandardCharsets.UTF_8))
                .doesNotContain("empresas/21/produtos/42", "objetoPath", "empresaId");
        assertThat(corpo.path("expiresAt").isTextual()).isTrue();
    }

    @Test
    void exigeReferenciasValidasERejeitaVinculoEntreEmpresasAntesDeAssinar() {
        var fixture = preparar("ref-proibida");
        var service = servico(Clock.systemUTC());

        assertThatThrownBy(() -> service.consultar(fixture.publicId(), " "))
                .isInstanceOf(ResponseStatusException.class)
                .satisfies(erro -> assertThat(((ResponseStatusException) erro).getStatusCode().value()).isEqualTo(400));
        verifyNoInteractions(lojas, publicacoes, disponibilidade, imagens, storage);

        EmpresaEntity outraEmpresa = new EmpresaEntity();
        outraEmpresa.setId(22L);
        fixture.publicacao().setEmpresa(outraEmpresa);
        when(lojas.findByPublicIdAndAtivoTrue(fixture.publicId())).thenReturn(Optional.of(fixture.loja()));
        when(publicacoes.buscarCatalogoPublicadoPorReferencia(EMPRESA_ID, 13L, "ref-proibida"))
                .thenReturn(Optional.of(fixture.publicacao()));

        assertThatThrownBy(() -> service.consultar(fixture.publicId(), "ref-proibida"))
                .isInstanceOf(ResponseStatusException.class)
                .satisfies(erro -> assertThat(((ResponseStatusException) erro).getStatusCode().value()).isEqualTo(404));
        verifyNoInteractions(disponibilidade, imagens, storage);
    }

    @Test
    void produtoInativoNaoDisponibilizaNemAssinaImagens() {
        var fixture = preparar("ref-inativa");
        when(disponibilidade.avaliar(fixture.produto(), true)).thenReturn(
                new DisponibilidadeLojaVirtualService.Resultado(
                        new ElegibilidadePublicacaoService.Resultado(
                                ElegibilidadePublicacaoService.Motivo.PRODUTO_INATIVO),
                        DisponibilidadeLojaVirtualService.Estado.UNCONTROLLED, null, null));
        var service = servico(Clock.systemUTC());

        assertThatThrownBy(() -> service.consultar(fixture.publicId(), "ref-inativa"))
                .isInstanceOf(ResponseStatusException.class)
                .satisfies(erro -> assertThat(((ResponseStatusException) erro).getStatusCode().value()).isEqualTo(404));
        verifyNoInteractions(imagens, storage);
    }

    @Test
    void duasLojasDoMesmoTenantConsultamAGaleriaUnicaDoProdutoMestre() throws Exception {
        var primeiraLoja = preparar("ref-loja-a");
        LojaVirtualEntity segundaLoja = new LojaVirtualEntity();
        ReflectionTestUtils.setField(segundaLoja, "id", 14L);
        segundaLoja.setEmpresa(primeiraLoja.empresa());
        PublicacaoProdutoLojaEntity segundaPublicacao = new PublicacaoProdutoLojaEntity();
        segundaPublicacao.setEmpresa(primeiraLoja.empresa());
        segundaPublicacao.setLoja(segundaLoja);
        segundaPublicacao.setProduto(primeiraLoja.produto());
        segundaPublicacao.setPublicado(true);
        segundaPublicacao.atribuirProductRefLegadoConfirmado("ref-loja-b", true);
        when(lojas.findByPublicIdAndAtivoTrue(segundaLoja.getPublicId())).thenReturn(Optional.of(segundaLoja));
        when(publicacoes.buscarCatalogoPublicadoPorReferencia(EMPRESA_ID, 14L, "ref-loja-b"))
                .thenReturn(Optional.of(segundaPublicacao));
        quandoElegivel(primeiraLoja.produto());
        ProdutoImagemEntity principal = imagem(primeiraLoja.produto(), 0, caminho(0));
        primeiraLoja.produto().setImagemPath(principal.getObjetoPath());
        when(imagens.findAllByEmpresaIdAndProduto_IdOrderByPosicaoAsc(EMPRESA_ID, PRODUTO_ID))
                .thenReturn(List.of(principal));
        var service = servico(Clock.systemUTC());

        JsonNode respostaLojaA = mapper().readTree(service.consultar(primeiraLoja.publicId(), "ref-loja-a").corpo());
        JsonNode respostaLojaB = mapper().readTree(service.consultar(segundaLoja.getPublicId(), "ref-loja-b").corpo());

        assertThat(java.net.URI.create(respostaLojaA.path("primary").path("url").asText()).getPath())
                .isEqualTo(java.net.URI.create(respostaLojaB.path("primary").path("url").asText()).getPath());
        verify(imagens, times(2)).findAllByEmpresaIdAndProduto_IdOrderByPosicaoAsc(EMPRESA_ID, PRODUTO_ID);
    }

    private CatalogoPublicoGaleriaService servico(Clock clock) {
        var signer = new ProdutoImagemLinkSigner("01234567890123456789012345678901", "https://api.test", 900);
        return new CatalogoPublicoGaleriaService(lojas, publicacoes, disponibilidade, imagens, storage,
                signer, mapper(), clock);
    }

    private Fixture preparar(String productRef) {
        EmpresaEntity empresa = new EmpresaEntity();
        empresa.setId(EMPRESA_ID);
        LojaVirtualEntity loja = new LojaVirtualEntity();
        ReflectionTestUtils.setField(loja, "id", 13L);
        loja.setEmpresa(empresa);
        ProdutoEntity produto = new ProdutoEntity();
        produto.setId(PRODUTO_ID);
        produto.setEmpresa(empresa);
        produto.setNome("Produto sintético");
        PublicacaoProdutoLojaEntity publicacao = new PublicacaoProdutoLojaEntity();
        publicacao.setEmpresa(empresa);
        publicacao.setLoja(loja);
        publicacao.setProduto(produto);
        publicacao.setPublicado(true);
        publicacao.atribuirProductRefLegadoConfirmado(productRef, true);
        UUID publicId = loja.getPublicId();
        when(lojas.findByPublicIdAndAtivoTrue(publicId)).thenReturn(Optional.of(loja));
        when(publicacoes.buscarCatalogoPublicadoPorReferencia(EMPRESA_ID, 13L, productRef))
                .thenReturn(Optional.of(publicacao));
        return new Fixture(empresa, loja, produto, publicacao, publicId);
    }

    private void quandoElegivel(ProdutoEntity produto) {
        when(disponibilidade.avaliar(produto, true)).thenReturn(new DisponibilidadeLojaVirtualService.Resultado(
                new ElegibilidadePublicacaoService.Resultado(null),
                DisponibilidadeLojaVirtualService.Estado.UNCONTROLLED, null, null));
    }

    private ObjectMapper mapper() {
        return new ObjectMapper().findAndRegisterModules()
                .disable(com.fasterxml.jackson.databind.SerializationFeature.WRITE_DATES_AS_TIMESTAMPS);
    }

    private ProdutoImagemEntity imagem(ProdutoEntity produto, int posicao, String caminho) {
        ProdutoImagemEntity imagem = new ProdutoImagemEntity();
        ReflectionTestUtils.setField(imagem, "id", UUID.randomUUID());
        imagem.setEmpresaId(EMPRESA_ID);
        imagem.setProduto(produto);
        imagem.setPosicao((short) posicao);
        imagem.setObjetoPath(caminho);
        return imagem;
    }

    private String caminho(int indice) {
        return "empresas/21/produtos/42/00000000-0000-0000-0000-00000000000" + indice + ".webp";
    }

    private record Fixture(EmpresaEntity empresa, LojaVirtualEntity loja, ProdutoEntity produto,
                           PublicacaoProdutoLojaEntity publicacao, UUID publicId) { }

    private static final class Relogio extends Clock {
        private final Instant instante;
        private Relogio(Instant instante) { this.instante = instante; }
        @Override public ZoneId getZone() { return ZoneId.of("UTC"); }
        @Override public Clock withZone(ZoneId zone) { return this; }
        @Override public Instant instant() { return instante; }
    }
}
