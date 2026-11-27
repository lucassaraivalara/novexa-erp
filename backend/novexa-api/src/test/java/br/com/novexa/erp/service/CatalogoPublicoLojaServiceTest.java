package br.com.novexa.erp.service;

import br.com.novexa.erp.entity.EmpresaEntity;
import br.com.novexa.erp.entity.LojaVirtualEntity;
import br.com.novexa.erp.entity.ProdutoEntity;
import br.com.novexa.erp.entity.PublicacaoProdutoLojaEntity;
import br.com.novexa.erp.repository.LojaVirtualRepository;
import br.com.novexa.erp.repository.PublicacaoProdutoLojaRepository;
import br.com.novexa.erp.storage.ArquivoStorageService;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.ZoneId;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class CatalogoPublicoLojaServiceTest {
    @Mock LojaVirtualRepository lojas;
    @Mock PublicacaoProdutoLojaRepository publicacoes;
    @Mock DisponibilidadeLojaVirtualService disponibilidade;
    @Mock ArquivoStorageService imagens;

    @Test void reutilizaSnapshotAteTtlERefleteAlteracoesPublicasNaNovaVersao() {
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
        when(disponibilidade.avaliar(produto)).thenReturn(new DisponibilidadeLojaVirtualService.Resultado(
                new ElegibilidadePublicacaoService.Resultado(null), DisponibilidadeLojaVirtualService.Estado.UNCONTROLLED,
                null, null));
        String urlImagem = "https://api.test/imagens/produtos/21/42?expires=123&signature=abc";
        when(imagens.obterUrlPublica(produto.getImagemPath(), 21L, 42L)).thenReturn(urlImagem);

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
        verify(lojas, times(1)).findByPublicIdAndAtivoTrue(idPublico);
        verify(publicacoes, times(1)).listarCatalogoPublicado(empresa.getId(), loja.getId());

        produto.setPrecoVenda(new BigDecimal("12.00"));
        clock.avancar(Duration.ofSeconds(61));
        var atualizado = service.consultar(idPublico);
        assertThat(atualizado.etag()).isNotEqualTo(inicial.etag());
        assertThat(new String(atualizado.corpo(), java.nio.charset.StandardCharsets.UTF_8)).contains("12.00");
        verify(lojas, times(2)).findByPublicIdAndAtivoTrue(idPublico);
        verify(publicacoes, times(2)).listarCatalogoPublicado(empresa.getId(), loja.getId());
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

    private static final class Relogio extends Clock {
        private Instant instante;
        private Relogio(Instant instante) { this.instante = instante; }
        void avancar(Duration duracao) { instante = instante.plus(duracao); }
        @Override public ZoneId getZone() { return ZoneId.of("UTC"); }
        @Override public Clock withZone(ZoneId zone) { return this; }
        @Override public Instant instant() { return instante; }
    }
}
