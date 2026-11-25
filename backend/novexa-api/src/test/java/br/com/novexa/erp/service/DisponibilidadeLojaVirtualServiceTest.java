package br.com.novexa.erp.service;

import br.com.novexa.erp.entity.EmpresaEntity;
import br.com.novexa.erp.entity.ModalidadeVenda;
import br.com.novexa.erp.entity.ProdutoEntity;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.*;
import static br.com.novexa.erp.service.DisponibilidadeLojaVirtualService.Estado.*;

class DisponibilidadeLojaVirtualServiceTest {
    private final ElegibilidadePublicacaoService elegibilidade = new ElegibilidadePublicacaoService();
    private final DisponibilidadeLojaVirtualService service = new DisponibilidadeLojaVirtualService(elegibilidade);

    private ProdutoEntity produto(boolean empresaControla, boolean produtoControla, String saldo) {
        var empresa = new EmpresaEntity();
        empresa.setControlaEstoque(empresaControla);
        var produto = new ProdutoEntity();
        produto.setEmpresa(empresa);
        produto.setAtivo(true);
        produto.setPrecoVenda(BigDecimal.TEN);
        produto.setModalidadeVenda(ModalidadeVenda.INTEIRA);
        produto.setUnidadeMedida("UN");
        produto.setControlaEstoque(produtoControla);
        produto.setEstoqueAtual(new BigDecimal(saldo));
        return produto;
    }

    @Test void controleDesligadoOmiteQuantidadesEAlertasMesmoSemSaldo() throws Exception {
        for (var controles : List.of(new boolean[]{false, false}, new boolean[]{false, true}, new boolean[]{true, false})) {
            for (var saldo : List.of("-5.000", "0.000", "2.000", "12.750")) {
                var produto = spy(produto(controles[0], controles[1], saldo));
                var resultado = service.avaliar(produto);
                assertThat(resultado.elegibilidade().elegivel()).isTrue();
                assertThat(resultado.disponibilidade()).isEqualTo(UNCONTROLLED);
                assertThat(resultado.quantidadeMaxima()).isNull();
                assertThat(resultado.estoqueBaixo()).isNull();
                var json = new ObjectMapper().valueToTree(resultado);
                assertThat(json.has("quantidadeMaxima")).isFalse();
                assertThat(json.has("estoqueBaixo")).isFalse();
                verify(produto, never()).getSaldoDisponivel();
                assertThat(produto.getEstoqueAtual()).isEqualByComparingTo(saldo);
            }
        }
    }

    @Test void saldoZeroOuNegativoEsgotaSemTornarProdutoInelegivel() {
        for (var saldo : List.of("0.000", "-0.500", "-12.000")) {
            var produto = produto(true, true, saldo);
            var resultado = service.avaliar(produto);
            assertThat(resultado.elegibilidade().elegivel()).isTrue();
            assertThat(resultado.disponibilidade()).isEqualTo(SOLD_OUT);
            assertThat(resultado.quantidadeMaxima()).isEqualByComparingTo("0");
            assertThat(resultado.estoqueBaixo()).isFalse();
            assertThat(produto.getEstoqueAtual()).isEqualByComparingTo(saldo);
        }
    }

    @Test void saldoPositivoUsaMaiorInteiroSemExcederSaldoDisponivel() {
        for (var saldo : List.of("4.500", "4.000", "9007199254740993.125")) {
            var produto = produto(true, true, saldo);
            var resultado = service.avaliar(produto);
            assertThat(resultado.disponibilidade()).isEqualTo(AVAILABLE);
            assertThat(resultado.quantidadeMaxima()).isEqualByComparingTo(
                    new BigDecimal(saldo).setScale(0, java.math.RoundingMode.FLOOR));
            assertThat(resultado.estoqueBaixo()).isFalse();
            assertThat(produto.getEstoqueAtual()).isEqualByComparingTo(saldo);
        }
    }

    @Test void menosDeUmaUnidadeDisponivelNaoPermiteQuantidadeInteira() {
        var resultado = service.avaliar(produto(true, true, "0.999"));
        assertThat(resultado.disponibilidade()).isEqualTo(SOLD_OUT);
        assertThat(resultado.quantidadeMaxima()).isEqualByComparingTo("0");
        assertThat(resultado.estoqueBaixo()).isFalse();
    }

    @Test void baixoParaQuantidadeInteiraVendavelEntreUmaETresUnidades() {
        for (var saldo : List.of("1.000", "2.000", "3.000", "1.500", "2.500", "3.999")) {
            var resultado = service.avaliar(produto(true, true, saldo));
            assertThat(resultado.disponibilidade()).isEqualTo(AVAILABLE);
            assertThat(resultado.estoqueBaixo()).isTrue();
        }
    }

    @Test void usaApuracaoExistenteSemRecalcularSaldoOuConverterPelaUnidade() {
        var produto = spy(produto(true, true, "100.000"));
        produto.setUnidadeMedida("KG");
        doReturn(new BigDecimal("2.500")).when(produto).getSaldoDisponivel();
        var resultado = service.avaliar(produto);
        assertThat(resultado.quantidadeMaxima()).isEqualByComparingTo("2");
        assertThat(resultado.estoqueBaixo()).isTrue();
        verify(produto).getSaldoDisponivel();
        assertThat(produto.getEstoqueAtual()).isEqualByComparingTo("100.000");
        assertThat(produto.getUnidadeMedida()).isEqualTo("KG");
    }

    @Test void reutilizaBloqueiosDeElegibilidadeSemExporDisponibilidadeParaInelegiveis() {
        for (var modalidade : new ModalidadeVenda[]{null, ModalidadeVenda.FRACIONADA}) {
            var produto = produto(false, false, "50");
            produto.setModalidadeVenda(modalidade);
            verificarInelegivel(produto);
        }
        var composto = produto(true, true, "50"); composto.setComposto(true);
        verificarInelegivel(composto);
        var inativo = produto(true, true, "50"); inativo.setAtivo(false);
        verificarInelegivel(inativo);
        var semPreco = produto(true, true, "50"); semPreco.setPrecoVenda(BigDecimal.ZERO);
        verificarInelegivel(semPreco);
    }

    private void verificarInelegivel(ProdutoEntity produto) {
        var resultado = service.avaliar(produto);
        assertThat(resultado.elegibilidade()).isEqualTo(elegibilidade.avaliar(produto));
        assertThat(resultado.elegibilidade().elegivel()).isFalse();
        assertThat(resultado.disponibilidade()).isNull();
        assertThat(resultado.quantidadeMaxima()).isNull();
        assertThat(resultado.estoqueBaixo()).isNull();
    }
}
