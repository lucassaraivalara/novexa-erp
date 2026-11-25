package br.com.novexa.erp.service;

import br.com.novexa.erp.entity.EmpresaEntity;
import br.com.novexa.erp.entity.LojaVirtualEntity;
import br.com.novexa.erp.entity.ModalidadeVenda;
import br.com.novexa.erp.entity.ProdutoEntity;
import br.com.novexa.erp.entity.PublicacaoProdutoLojaEntity;
import br.com.novexa.erp.repository.LojaVirtualRepository;
import br.com.novexa.erp.repository.PublicacaoProdutoLojaRepository;
import br.com.novexa.erp.storage.ArquivoStorageService;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.*;

class CatalogoPublicacaoManualTest {
    @Test
    void catalogoVazioAcompanhaPublicacaoManualEDespublicacaoAposTtl() {
        var lojas = mock(LojaVirtualRepository.class);
        var publicacoes = mock(PublicacaoProdutoLojaRepository.class);
        var disponibilidade = mock(DisponibilidadeLojaVirtualService.class);
        var imagens = mock(ArquivoStorageService.class);
        var agora = new Relogio(Instant.parse("2026-11-16T12:00:00Z"));
        var service = new CatalogoPublicoLojaService(lojas, publicacoes, disponibilidade, imagens,
                new ObjectMapper(), agora);
        var empresa = new EmpresaEntity();
        var loja = new LojaVirtualEntity();
        loja.setEmpresa(empresa);
        var publicId = UUID.randomUUID();
        var publicados = new ArrayList<PublicacaoProdutoLojaEntity>();
        when(lojas.findByPublicIdAndAtivoTrue(publicId)).thenReturn(Optional.of(loja));
        when(publicacoes.listarCatalogoPublicado(isNull(), isNull())).thenAnswer(ignored -> List.copyOf(publicados));

        assertThat(corpo(service.consultar(publicId).corpo())).isEqualTo("{\"produtos\":[]}");

        var produto = new ProdutoEntity();
        produto.setEmpresa(empresa);
        produto.setNome("Produto ERP de teste");
        produto.setPrecoVenda(BigDecimal.TEN);
        produto.setAtivo(true);
        produto.setModalidadeVenda(ModalidadeVenda.INTEIRA);
        var publicacao = new PublicacaoProdutoLojaEntity();
        publicacao.setEmpresa(empresa);
        publicacao.setLoja(loja);
        publicacao.setProduto(produto);
        publicacao.setPublicado(true);
        publicacao.atribuirProductRefLegadoConfirmado("ref-piloto", true);
        publicados.add(publicacao);
        when(disponibilidade.avaliar(produto)).thenReturn(new DisponibilidadeLojaVirtualService.Resultado(
                new ElegibilidadePublicacaoService.Resultado(null), DisponibilidadeLojaVirtualService.Estado.UNCONTROLLED,
                null, null));
        when(imagens.obterUrlPublica(null)).thenReturn(null);

        agora.avancar(Duration.ofSeconds(61));
        var publicado = corpo(service.consultar(publicId).corpo());
        assertThat(publicado).contains("\"productRef\":\"ref-piloto\"").doesNotContain("produtoId");

        publicados.clear();
        agora.avancar(Duration.ofSeconds(61));
        assertThat(corpo(service.consultar(publicId).corpo())).isEqualTo("{\"produtos\":[]}");
        verify(publicacoes, times(3)).listarCatalogoPublicado(null, null);
    }

    private static String corpo(byte[] bytes) {
        return new String(bytes, java.nio.charset.StandardCharsets.UTF_8);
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
