package br.com.novexa.erp.service;

import br.com.novexa.erp.entity.ProdutoEntity;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

class ElegibilidadePublicacaoServiceTest {

    private final ElegibilidadePublicacaoService elegibilidade = new ElegibilidadePublicacaoService();

    @Test
    void recusaProdutoInativo() {
        var produto = produto("UN");
        produto.setAtivo(false);

        assertThat(elegibilidade.avaliar(produto).motivo())
                .isEqualTo(ElegibilidadePublicacaoService.Motivo.PRODUTO_INATIVO);
    }

    @Test
    void recusaPrecoAusenteOuNaoPositivo() {
        for (var preco : new BigDecimal[]{null, BigDecimal.ZERO, new BigDecimal("-0.01")}) {
            var produto = produto("UN");
            produto.setPrecoVenda(preco);

            assertThat(elegibilidade.avaliar(produto).motivo())
                    .isEqualTo(ElegibilidadePublicacaoService.Motivo.PRECO_INVALIDO);
        }
    }

    @Test
    void recusaKitOuProdutoComposto() {
        for (var unidade : List.of("UN", "KG", "MEDIDA-LEGADA")) {
            var produto = produto(unidade);
            produto.setComposto(true);
            assertThat(elegibilidade.avaliar(produto).motivo())
                    .isEqualTo(ElegibilidadePublicacaoService.Motivo.PRODUTO_COMPOSTO);
        }
    }

    @Test
    void unidadeOuClassificacaoAnteriorNaoImpedemPublicacao() {
        for (var unidade : List.of("UN", "KG", "L", "MEDIDA-LEGADA")) {
            var produto = produto(unidade);
            produto.setEstoqueAtual(new BigDecimal("12.750"));

            var resultado = elegibilidade.avaliar(produto);

            assertThat(resultado.elegivel()).isTrue();
            assertThat(resultado.motivo()).isNull();
            assertThat(produto.getEstoqueAtual()).isEqualByComparingTo("12.750");
        }
    }

    @Test
    void aceitaInteiraSemInferirPelaUnidadeSaldoOuControleDeEstoque() {
        for (var unidade : List.of("UN", "KG", "L")) {
            for (var saldo : List.of("12.750", "1.000", "0.000", "-1.250")) {
                for (var controlaEstoque : List.of(true, false)) {
                    var produto = produto(unidade);
                    produto.setEstoqueAtual(new BigDecimal(saldo));
                    produto.setControlaEstoque(controlaEstoque);

                    var resultado = elegibilidade.avaliar(produto);

                    assertThat(resultado.elegivel()).isTrue();
                    assertThat(resultado.motivo()).isNull();
                    assertThat(produto.getEstoqueAtual()).isEqualByComparingTo(saldo);
                    assertThat(produto.getControlaEstoque()).isEqualTo(controlaEstoque);
                }
            }
        }
    }

    @Test
    void informaTodasAsPendenciasSemAlterarOMotivoPrincipalHistorico() {
        var produto = produto("UN");
        produto.setAtivo(false);
        produto.setPrecoVenda(BigDecimal.ZERO);
        produto.setComposto(true);

        assertThat(elegibilidade.avaliarTodos(produto)).containsExactly(
                ElegibilidadePublicacaoService.Motivo.PRODUTO_INATIVO,
                ElegibilidadePublicacaoService.Motivo.PRECO_INVALIDO,
                ElegibilidadePublicacaoService.Motivo.PRODUTO_COMPOSTO);
        assertThat(elegibilidade.avaliar(produto).motivo())
                .isEqualTo(ElegibilidadePublicacaoService.Motivo.PRODUTO_INATIVO);
        assertThat(elegibilidade.descreverPendencias(produto))
                .extracting("codigo")
                .containsExactly("PRODUTO_INATIVO", "PRECO_INVALIDO", "PRODUTO_COMPOSTO");
        assertThat(elegibilidade.descreverPendencias(produto).get(1).camposResponsaveis())
                .containsExactly("Preço de venda: ausente ou menor/igual a R$ 0,00");
    }

    @Test
    private ProdutoEntity produto(String unidade) {
        var produto = new ProdutoEntity();
        produto.setNome("Produto de teste");
        produto.setUnidadeMedida(unidade);
        produto.setPrecoVenda(new BigDecimal("10.00"));
        produto.setAtivo(true);
        return produto;
    }
}
