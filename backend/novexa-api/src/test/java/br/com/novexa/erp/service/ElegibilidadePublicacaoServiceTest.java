package br.com.novexa.erp.service;

import br.com.novexa.erp.entity.ProdutoEntity;
import br.com.novexa.erp.entity.ModalidadeVenda;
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
        for (var modalidade : new ModalidadeVenda[]{null, ModalidadeVenda.INTEIRA, ModalidadeVenda.FRACIONADA}) {
            var produto = produto("UN");
            produto.setModalidadeVenda(modalidade);
            produto.setComposto(true);
            assertThat(elegibilidade.avaliar(produto).motivo())
                    .isEqualTo(ElegibilidadePublicacaoService.Motivo.PRODUTO_COMPOSTO);
        }
    }

    @Test
    void mantemModalidadeDesconhecidaBloqueadaSemInferirPelaUnidadeOuSaldo() {
        for (var unidade : List.of("UN", "KG", "L")) {
            var produto = produto(unidade);
            produto.setModalidadeVenda(null);
            produto.setEstoqueAtual(new BigDecimal("12.750"));

            var resultado = elegibilidade.avaliar(produto);

            assertThat(resultado.elegivel()).isFalse();
            assertThat(resultado.motivo())
                    .isEqualTo(ElegibilidadePublicacaoService.Motivo.MODALIDADE_VENDA_DESCONHECIDA);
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
                    assertThat(produto.getModalidadeVenda()).isEqualTo(ModalidadeVenda.INTEIRA);
                    assertThat(produto.getControlaEstoque()).isEqualTo(controlaEstoque);
                }
            }
        }
    }

    @Test
    void recusaFracionadaMesmoComUnidadeUnESaldoInteiro() {
        var produto = produto("UN");
        produto.setModalidadeVenda(ModalidadeVenda.FRACIONADA);
        produto.setEstoqueAtual(new BigDecimal("12.000"));
        produto.setControlaEstoque(false);

        var resultado = elegibilidade.avaliar(produto);

        assertThat(resultado.elegivel()).isFalse();
        assertThat(resultado.motivo()).isEqualTo(ElegibilidadePublicacaoService.Motivo.MODALIDADE_VENDA_FRACIONADA);
        assertThat(produto.getEstoqueAtual()).isEqualByComparingTo("12.000");
        assertThat(produto.getModalidadeVenda()).isEqualTo(ModalidadeVenda.FRACIONADA);
    }

    private ProdutoEntity produto(String unidade) {
        var produto = new ProdutoEntity();
        produto.setNome("Produto de teste");
        produto.setUnidadeMedida(unidade);
        produto.setPrecoVenda(new BigDecimal("10.00"));
        produto.setAtivo(true);
        produto.setModalidadeVenda(ModalidadeVenda.INTEIRA);
        return produto;
    }
}
