package br.com.novexa.erp.service;

import br.com.novexa.erp.controller.CatalogoPublicoLojaController;
import br.com.novexa.erp.controller.ProdutoImagemController;
import br.com.novexa.erp.entity.EmpresaEntity;
import br.com.novexa.erp.entity.ClassificacaoOnline;
import br.com.novexa.erp.entity.CategoriaProdutoEntity;
import br.com.novexa.erp.entity.LojaVirtualEntity;
import br.com.novexa.erp.entity.ProdutoEntity;
import br.com.novexa.erp.entity.PublicacaoProdutoLojaEntity;
import br.com.novexa.erp.repository.LojaVirtualRepository;
import br.com.novexa.erp.repository.ProdutoAuditoriaRepository;
import br.com.novexa.erp.repository.ProdutoRepository;
import br.com.novexa.erp.repository.PublicacaoProdutoLojaRepository;
import br.com.novexa.erp.storage.ArquivoStorageService;
import br.com.novexa.erp.storage.ProdutoImagemLinkSigner;
import br.com.novexa.erp.support.ImagemWebpTeste;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.transaction.support.TransactionSynchronizationManager;

import java.math.BigDecimal;
import java.net.URI;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.ZoneId;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class CatalogoPublicoLojaServiceTest {
    @Mock LojaVirtualRepository lojas;
    @Mock PublicacaoProdutoLojaRepository publicacoes;
    @Mock DisponibilidadeLojaVirtualService disponibilidade;
    @Mock ArquivoStorageService imagens;
    @Mock ProdutoAuditoriaRepository auditoria;

    @Test void reutilizaSnapshotAteValidadeMaisProximaERefleteAlteracoesPublicasNaNovaVersao() {
        var clock = new Relogio(Instant.parse("2026-01-01T00:00:00Z"));
        var service = new CatalogoPublicoLojaService(lojas, publicacoes, disponibilidade, imagens,
                new ObjectMapper(), clock);
        var empresa = new EmpresaEntity();
        empresa.setId(21L);
        var loja = new LojaVirtualEntity();
        loja.setEmpresa(empresa); loja.setNome("Loja");
        var produto = new ProdutoEntity();
        produto.setId(42L); produto.setEmpresa(empresa); produto.setNome("Produto");
        produto.setPrecoVenda(BigDecimal.TEN); produto.setUnidadeMedida("UN");
        produto.setImagemPath("empresas/21/produtos/42/01234567-89ab-cdef-0123-456789abcdef.webp");
        var publicacao = new PublicacaoProdutoLojaEntity();
        publicacao.setEmpresa(empresa); publicacao.setLoja(loja); publicacao.setProduto(produto); publicacao.setPublicado(true);
        publicacao.atribuirProductRefLegadoConfirmado(UUID.randomUUID().toString(), true);
        var idPublico = UUID.randomUUID();
        when(lojas.findByPublicIdAndAtivoTrue(idPublico)).thenReturn(Optional.of(loja));
        when(publicacoes.listarCatalogoPublicado(empresa.getId(), loja.getId())).thenReturn(List.of(publicacao));
        when(disponibilidade.avaliar(produto, true)).thenReturn(new DisponibilidadeLojaVirtualService.Resultado(
                new ElegibilidadePublicacaoService.Resultado(null), DisponibilidadeLojaVirtualService.Estado.UNCONTROLLED,
                null, null));
        String urlImagem = "https://api.test/imagens/produtos/21/42?expires=1767225630&signature=abc";
        String urlImagemRenovada = "https://api.test/imagens/produtos/21/42?expires=1767226531&signature=def";
        when(imagens.obterUrlPublica(produto.getImagemPath(), 21L, 42L))
                .thenReturn(urlImagem, urlImagemRenovada);

        var inicial = service.consultar(idPublico);
        assertThat(publicacao.getProductRefExpostoEm()).isNotNull();
        var hit = service.consultar(idPublico);
        assertThat(hit.etag()).isEqualTo(inicial.etag());
        assertThat(new String(hit.corpo(), java.nio.charset.StandardCharsets.UTF_8)).contains("\"disponibilidade\":\"UNCONTROLLED\"");
        assertThat(new String(hit.corpo(), java.nio.charset.StandardCharsets.UTF_8))
                .contains("\"productRef\":\"" + publicacao.getProductRef() + "\"")
                .contains("\"unidadeMedida\":\"UN\"")
                .doesNotContain("modalidadeVenda")
                .contains(urlImagem)
                .doesNotContain("produtoId");
        verify(imagens).obterUrlPublica(produto.getImagemPath(), 21L, 42L);
        verify(lojas, times(2)).findByPublicIdAndAtivoTrue(idPublico);
        verify(publicacoes, times(2)).listarCatalogoPublicado(empresa.getId(), loja.getId());

        produto.setPrecoVenda(new BigDecimal("12.00"));
        clock.avancar(Duration.ofSeconds(31));
        var atualizado = service.consultar(idPublico);
        assertThat(atualizado.etag()).isNotEqualTo(inicial.etag());
        assertThat(new String(atualizado.corpo(), java.nio.charset.StandardCharsets.UTF_8)).contains("12.00");
        assertThat(new String(atualizado.corpo(), java.nio.charset.StandardCharsets.UTF_8))
                .contains(urlImagemRenovada).doesNotContain(urlImagem);
        verify(imagens, times(2)).obterUrlPublica(produto.getImagemPath(), 21L, 42L);
        verify(lojas, times(3)).findByPublicIdAndAtivoTrue(idPublico);
        verify(publicacoes, times(3)).listarCatalogoPublicado(empresa.getId(), loja.getId());
    }

    @Test void catalogoIgnoraVinculoQueCruzaEmpresasSemSolicitarImagemDoOutroTenant() {
        var empresaLoja = new EmpresaEntity();
        empresaLoja.setId(21L);
        var empresaProduto = new EmpresaEntity();
        empresaProduto.setId(22L);
        var loja = new LojaVirtualEntity();
        loja.setEmpresa(empresaLoja);
        var produto = new ProdutoEntity();
        produto.setId(42L);
        produto.setEmpresa(empresaProduto);
        produto.setNome("Produto de outra empresa");
        produto.setPrecoVenda(BigDecimal.TEN);
        var vinculo = new PublicacaoProdutoLojaEntity();
        vinculo.setEmpresa(empresaLoja);
        vinculo.setLoja(loja);
        vinculo.setProduto(produto);
        vinculo.setPublicado(true);
        var publicId = UUID.randomUUID();
        when(lojas.findByPublicIdAndAtivoTrue(publicId)).thenReturn(Optional.of(loja));
        when(publicacoes.listarCatalogoPublicado(21L, null)).thenReturn(List.of(vinculo));
        var service = new CatalogoPublicoLojaService(lojas, publicacoes, disponibilidade, imagens,
                new ObjectMapper(), Clock.systemUTC());

        var resposta = service.consultar(publicId);

        assertThat(new String(resposta.corpo(), java.nio.charset.StandardCharsets.UTF_8))
                .isEqualTo("{\"produtos\":[]}");
        verifyNoInteractions(disponibilidade, imagens);
    }

    @Test void catalogoExpoeProdutoMesmoComNcmFiscalDaListaAnteriormenteBloqueada() {
        var empresa = new EmpresaEntity();
        empresa.setId(21L);
        var loja = new LojaVirtualEntity();
        loja.setEmpresa(empresa);
        var produto = new ProdutoEntity();
        produto.setId(42L);
        produto.setEmpresa(empresa);
        produto.setNome("Tabaco Hakkah 20g");
        produto.setCategoria(new CategoriaProdutoEntity(empresa, "Fumígenos", true));
        produto.setAtivo(true);
        produto.setPrecoVenda(BigDecimal.TEN);
        produto.setNcm("24031100");
        produto.setClassificacaoOnline(ClassificacaoOnline.PERMITIDO);
        var vinculo = new PublicacaoProdutoLojaEntity();
        vinculo.setEmpresa(empresa);
        vinculo.setLoja(loja);
        vinculo.setProduto(produto);
        vinculo.setPublicado(true);
        var publicId = UUID.randomUUID();
        when(lojas.findByPublicIdAndAtivoTrue(publicId)).thenReturn(Optional.of(loja));
        when(publicacoes.listarCatalogoPublicado(21L, null)).thenReturn(List.of(vinculo));
        var service = new CatalogoPublicoLojaService(lojas, publicacoes,
                new DisponibilidadeLojaVirtualService(new ElegibilidadePublicacaoService()), imagens,
                new ObjectMapper(), Clock.systemUTC());

        var resposta = service.consultar(publicId);

        assertThat(new String(resposta.corpo(), java.nio.charset.StandardCharsets.UTF_8))
                .contains("Tabaco Hakkah 20g").contains("\"elegibilidadeOnline\":\"APPROVED\"");
        assertThat(vinculo.getProductRefExpostoEm()).isNotNull();
    }

    @Test void catalogoPreservaVinculoLegadoAtivoSemReclassificarProdutoAutomatico() {
        var empresa = new EmpresaEntity();
        empresa.setId(21L);
        var loja = new LojaVirtualEntity();
        loja.setEmpresa(empresa);
        var produto = new ProdutoEntity();
        produto.setId(43L);
        produto.setEmpresa(empresa);
        produto.setNome("Produto automático legado");
        produto.setAtivo(true);
        produto.setPrecoVenda(BigDecimal.TEN);
        produto.setClassificacaoOnline(ClassificacaoOnline.AUTOMATICA);
        var vinculo = new PublicacaoProdutoLojaEntity();
        vinculo.setEmpresa(empresa);
        vinculo.setLoja(loja);
        vinculo.setProduto(produto);
        vinculo.setPublicado(true);
        var publicId = UUID.randomUUID();
        when(lojas.findByPublicIdAndAtivoTrue(publicId)).thenReturn(Optional.of(loja));
        when(publicacoes.listarCatalogoPublicado(empresa.getId(), loja.getId())).thenReturn(List.of(vinculo));
        var service = new CatalogoPublicoLojaService(lojas, publicacoes,
                new DisponibilidadeLojaVirtualService(new ElegibilidadePublicacaoService()), imagens,
                new ObjectMapper(), Clock.systemUTC());

        var resposta = service.consultar(publicId);

        assertThat(new String(resposta.corpo(), java.nio.charset.StandardCharsets.UTF_8))
                .contains("Produto automático legado")
                .contains("\"elegibilidadeOnline\":\"APPROVED\"")
                .contains("\"motivoElegibilidade\":\"SEM_RESTRICAO_ESPECIFICA\"");
        assertThat(vinculo.isPublicado()).isTrue();
        assertThat(vinculo.getProductRefExpostoEm()).isNotNull();
        assertThat(produto.getClassificacaoOnline()).isEqualTo(ClassificacaoOnline.AUTOMATICA);
    }

    @Test void invalidaCatalogosDaEmpresaSomenteAposCommitDaPublicacao() {
        var clock = new Relogio(Instant.parse("2026-01-01T00:00:00Z"));
        var empresa = new EmpresaEntity();
        empresa.setId(21L);
        var loja = new LojaVirtualEntity();
        loja.setEmpresa(empresa);
        var produto = new ProdutoEntity();
        produto.setId(42L);
        produto.setEmpresa(empresa);
        produto.setNome("Produto permitido");
        produto.setAtivo(true);
        produto.setPrecoVenda(BigDecimal.TEN);
        var publicacao = new PublicacaoProdutoLojaEntity();
        publicacao.setEmpresa(empresa);
        publicacao.setLoja(loja);
        publicacao.setProduto(produto);
        publicacao.setPublicado(true);
        var publicId = UUID.randomUUID();
        when(lojas.findByPublicIdAndAtivoTrue(publicId)).thenReturn(Optional.of(loja));
        when(publicacoes.listarCatalogoPublicado(21L, null)).thenReturn(List.of(), List.of(), List.of(publicacao));
        when(disponibilidade.avaliar(produto, true)).thenReturn(new DisponibilidadeLojaVirtualService.Resultado(
                new ElegibilidadePublicacaoService.Resultado(null), DisponibilidadeLojaVirtualService.Estado.UNCONTROLLED,
                null, null));
        var service = new CatalogoPublicoLojaService(lojas, publicacoes, disponibilidade, imagens,
                new ObjectMapper(), clock);

        var anterior = service.consultar(publicId);
        TransactionSynchronizationManager.initSynchronization();
        try {
            service.invalidarEmpresaAposCommit(empresa.getId());
            assertThat(service.consultar(publicId).etag()).isEqualTo(anterior.etag());
            TransactionSynchronizationManager.getSynchronizations()
                    .forEach(sincronizacao -> sincronizacao.afterCommit());
        } finally {
            TransactionSynchronizationManager.clearSynchronization();
        }

        var atualizado = service.consultar(publicId);

        assertThat(new String(anterior.corpo(), java.nio.charset.StandardCharsets.UTF_8))
                .isEqualTo("{\"produtos\":[]}");
        assertThat(new String(atualizado.corpo(), java.nio.charset.StandardCharsets.UTF_8))
                .contains("Produto permitido");
        assertThat(atualizado.etag()).isNotEqualTo(anterior.etag());
    }

    @Test void revalidaRetiradaEmergencialAntesDeReutilizarCatalogoEmCache() throws Exception {
        var empresa = new EmpresaEntity();
        empresa.setId(21L);
        var loja = new LojaVirtualEntity();
        loja.setEmpresa(empresa);
        var produto = new ProdutoEntity();
        produto.setId(42L);
        produto.setEmpresa(empresa);
        produto.setNome("Produto publicado");
        produto.setAtivo(true);
        produto.setPrecoVenda(BigDecimal.TEN);
        String path = "empresas/21/produtos/42/01234567-89ab-cdef-0123-456789abcdef.webp";
        produto.setImagemPath(path);
        var publicacao = new PublicacaoProdutoLojaEntity();
        publicacao.setEmpresa(empresa);
        publicacao.setLoja(loja);
        publicacao.setProduto(produto);
        publicacao.setPublicado(true);
        publicacao.atribuirProductRefLegadoConfirmado("ref-emergencia", true);
        var publicId = UUID.randomUUID();
        when(lojas.findByPublicIdAndAtivoTrue(publicId)).thenReturn(Optional.of(loja));
        when(publicacoes.listarCatalogoPublicado(21L, null)).thenReturn(List.of(publicacao));
        when(disponibilidade.avaliar(produto, true)).thenReturn(new DisponibilidadeLojaVirtualService.Resultado(
                new ElegibilidadePublicacaoService.Resultado(null), DisponibilidadeLojaVirtualService.Estado.UNCONTROLLED,
                null, null));
        when(auditoria.existsByEmpresa_IdAndProduto_IdAndCampoAndValorAnteriorAndValorNovo(
                21L, 42L, "IMAGEM_EMERGENCIAL", path, "RETIRADA")).thenReturn(false, true, true);
        when(imagens.obterUrlPublica(path, 21L, 42L)).thenReturn("https://api.test/signed");
        var service = new CatalogoPublicoLojaService(lojas, publicacoes, disponibilidade, imagens,
                new ObjectMapper(), Clock.systemUTC());
        org.springframework.test.util.ReflectionTestUtils.setField(service, "auditoria", auditoria);

        var inicial = service.consultar(publicId);
        var respostaAposRetirada = service.consultar(publicId);

        assertThat(new String(inicial.corpo(), java.nio.charset.StandardCharsets.UTF_8)).contains("https://api.test/signed");
        assertThat(new String(respostaAposRetirada.corpo(), java.nio.charset.StandardCharsets.UTF_8))
                .doesNotContain("https://api.test/signed");
        verify(imagens, times(1)).obterUrlPublica(path, 21L, 42L);
    }

    @Test void contratoPublicoUsaUrlHmacEInvalidaEtagAoTrocarOuRemoverImagem() throws Exception {
        EmpresaEntity empresa = new EmpresaEntity();
        empresa.setId(21L);
        LojaVirtualEntity loja = new LojaVirtualEntity();
        org.springframework.test.util.ReflectionTestUtils.setField(loja, "id", 13L);
        loja.setEmpresa(empresa);
        loja.setNome("Loja pública sintética");
        ProdutoEntity produto = new ProdutoEntity();
        produto.setId(42L);
        produto.setEmpresa(empresa);
        produto.setNome("Produto sintético");
        produto.setUnidadeMedida("UN");
        produto.setPrecoVenda(BigDecimal.TEN);
        String chaveInicial = "empresas/21/produtos/42/01234567-89ab-cdef-0123-456789abcdef.webp";
        String chaveNova = "empresas/21/produtos/42/11234567-89ab-cdef-0123-456789abcdef.webp";
        produto.setImagemPath(chaveInicial);
        PublicacaoProdutoLojaEntity publicacao = new PublicacaoProdutoLojaEntity();
        publicacao.setEmpresa(empresa);
        publicacao.setLoja(loja);
        publicacao.setProduto(produto);
        publicacao.setPublicado(true);
        publicacao.atribuirProductRefLegadoConfirmado("ref-sintetica", true);
        var publicId = loja.getPublicId();
        when(lojas.findByPublicIdAndAtivoTrue(publicId)).thenReturn(Optional.of(loja));
        when(publicacoes.listarCatalogoPublicado(21L, 13L)).thenReturn(List.of(publicacao));
        when(disponibilidade.avaliar(produto, true)).thenReturn(new DisponibilidadeLojaVirtualService.Resultado(
                new ElegibilidadePublicacaoService.Resultado(null),
                DisponibilidadeLojaVirtualService.Estado.UNCONTROLLED, null, null));

        ProdutoImagemLinkSigner signer = new ProdutoImagemLinkSigner(
                "01234567890123456789012345678901", "https://api.test", 900);
        when(imagens.obterUrlPublica(org.mockito.ArgumentMatchers.anyString(),
                org.mockito.ArgumentMatchers.eq(21L), org.mockito.ArgumentMatchers.eq(42L)))
                .thenAnswer(chamada -> signer.url(chamada.getArgument(0), 21L, 42L));
        byte[] webp = ImagemWebpTeste.bytes();
        when(imagens.lerImagem(chaveInicial)).thenReturn(webp);
        when(imagens.lerImagem(chaveNova)).thenReturn(webp);

        CatalogoPublicoLojaService service = new CatalogoPublicoLojaService(
                lojas, publicacoes, disponibilidade, imagens, new ObjectMapper(), Clock.systemUTC());
        CatalogoPublicoLojaController catalogoController = new CatalogoPublicoLojaController(service);
        ProdutoRepository produtos = mock(ProdutoRepository.class);
        when(produtos.findByIdAndEmpresaId(42L, 21L)).thenReturn(Optional.of(produto));
        ProdutoImagemController imagemController = new ProdutoImagemController(produtos, imagens, signer);
        org.springframework.test.util.ReflectionTestUtils.setField(imagemController, "auditoria",
                mock(ProdutoAuditoriaRepository.class));

        var primeiraResposta = catalogoController.consultar(publicId, null);
        assertThat(primeiraResposta.getStatusCode().value()).isEqualTo(200);
        assertThat(primeiraResposta.getHeaders().getCacheControl()).contains("public", "max-age=0", "must-revalidate");
        String etagInicial = primeiraResposta.getHeaders().getETag();
        var primeiroProduto = new ObjectMapper().readTree(primeiraResposta.getBody())
                .path("produtos").get(0);
        String urlInicial = primeiroProduto.path("imagemUrl").asText();
        URI uriImagem = URI.create(urlInicial);
        assertThat(uriImagem.getScheme()).isEqualTo("https");
        assertThat(uriImagem.getHost()).isEqualTo("api.test");
        assertThat(uriImagem.getRawPath()).isEqualTo("/imagens/produtos/21/42");
        long expiraEm = expiraEm(uriImagem);
        String assinatura = assinatura(uriImagem);
        assertThat(expiraEm - java.time.Instant.now().getEpochSecond()).isBetween(850L, 900L);

        var imagem = imagemController.obterImagem(21L, 42L, expiraEm, assinatura);
        assertThat(imagem.getStatusCode().value()).isEqualTo(200);
        assertThat(imagem.getHeaders().getContentType().toString()).isEqualTo("image/webp");
        assertThat(imagem.getHeaders().getCacheControl()).contains("private", "max-age=300");
        assertThat(imagem.getBody()).containsExactly(webp);
        assertThat(catalogoController.consultar(publicId, etagInicial).getStatusCode().value()).isEqualTo(304);

        produto.setImagemPath(chaveNova);
        service.invalidarEmpresa(21L);
        var respostaSubstituida = catalogoController.consultar(publicId, etagInicial);
        assertThat(respostaSubstituida.getStatusCode().value()).isEqualTo(200);
        assertThat(respostaSubstituida.getHeaders().getETag()).isNotEqualTo(etagInicial);
        String urlNova = new ObjectMapper().readTree(respostaSubstituida.getBody())
                .path("produtos").get(0).path("imagemUrl").asText();
        assertThat(urlNova).isNotEqualTo(urlInicial);
        URI uriImagemNova = URI.create(urlNova);
        var imagemSubstituida = imagemController.obterImagem(21L, 42L,
                expiraEm(uriImagemNova), assinatura(uriImagemNova));
        assertThat(imagemSubstituida.getStatusCode().value()).isEqualTo(200);
        assertThat(imagemSubstituida.getBody()).containsExactly(webp);
        assertThatThrownBy(() -> imagemController.obterImagem(21L, 42L, expiraEm, assinatura))
                .isInstanceOf(org.springframework.web.server.ResponseStatusException.class);

        produto.setImagemPath(null);
        service.invalidarEmpresa(21L);
        var respostaRemovida = catalogoController.consultar(publicId, respostaSubstituida.getHeaders().getETag());
        assertThat(respostaRemovida.getStatusCode().value()).isEqualTo(200);
        assertThat(respostaRemovida.getHeaders().getETag()).isNotEqualTo(respostaSubstituida.getHeaders().getETag());
        assertThat(new ObjectMapper().readTree(respostaRemovida.getBody())
                .path("produtos").get(0).has("imagemUrl")).isFalse();
    }

    private long expiraEm(URI url) {
        return Long.parseLong(java.util.Arrays.stream(url.getRawQuery().split("&"))
                .filter(parametro -> parametro.startsWith("expires="))
                .findFirst().orElseThrow().substring("expires=".length()));
    }

    private String assinatura(URI url) {
        return java.util.Arrays.stream(url.getRawQuery().split("&"))
                .filter(parametro -> parametro.startsWith("signature="))
                .findFirst().orElseThrow().substring("signature=".length());
    }

    private static final class Relogio extends Clock {
        private Instant instante;
        private Relogio(Instant instante) { this.instante = instante; }
        void avancar(Duration duracao) { instante = instante.plus(duracao); }
        @Override public ZoneId getZone() { return ZoneId.of("UTC"); }
        @Override public Clock withZone(ZoneId zone) { return this; }
        @Override public Instant instant() { return instante; }
    }
}
