package br.com.novexa.erp.service;

import static org.junit.jupiter.api.Assertions.*;
import java.math.BigDecimal;
import java.util.List;
import java.util.UUID;
import br.com.novexa.erp.entity.CondicaoItemDevolucao;
import br.com.novexa.erp.entity.EmpresaEntity;
import br.com.novexa.erp.entity.ItemVendaEntity;
import br.com.novexa.erp.entity.MeioReembolsoDevolucao;
import br.com.novexa.erp.entity.SessaoCaixaEntity;
import br.com.novexa.erp.entity.UsuarioEntity;
import br.com.novexa.erp.entity.VendaEntity;
import static org.mockito.Mockito.*;
import org.junit.jupiter.api.Test;

class CalculoDevolucaoTest {
    private static BigDecimal d(String valor) { return new BigDecimal(valor); }

    @Test void rateiaCentavoComDesempatePelaOrdem() {
        var valores = CalculoDevolucao.ratear(List.of(
                new CalculoDevolucao.Item(2, 1, d("1.00")),
                new CalculoDevolucao.Item(1, 0, d("1.00"))), d("0.01"));
        assertEquals(d("0.99"), valores.get(1L));
        assertEquals(d("1.00"), valores.get(2L));
    }

    @Test void devolucoesSucessivasDistribuemCentavos() {
        assertEquals(d("0.33"), CalculoDevolucao.valorParcial(d("1.00"), d("3"), d("0"), d("1")));
        assertEquals(d("0.34"), CalculoDevolucao.valorParcial(d("1.00"), d("3"), d("1"), d("1")));
        assertEquals(d("0.33"), CalculoDevolucao.valorParcial(d("1.00"), d("3"), d("2"), d("1")));
    }

    @Test void fracionamentoEExcesso() {
        assertEquals(d("2.50"), CalculoDevolucao.valorParcial(d("10.00"), d("1.000"), d("0"), d("0.250")));
        assertEquals(d("7.50"), CalculoDevolucao.valorParcial(d("10.00"), d("1.000"), d("0.250"), d("0.750")));
        assertThrows(IllegalArgumentException.class, () -> CalculoDevolucao.valorParcial(d("10.00"), d("1"), d("0.250"), d("0.751")));
    }

    @Test void recusaHistoricoInconsistente() {
        assertThrows(IllegalArgumentException.class, () -> CalculoDevolucao.ratear(
                List.of(new CalculoDevolucao.Item(1, 0, d("1.00"))), d("1.01")));
    }

    @Test void preparaAgregadoComValorCalculadoDoSnapshotOriginal() {
        var empresa = mock(EmpresaEntity.class);
        when(empresa.getId()).thenReturn(7L);
        var venda = mock(VendaEntity.class);
        when(venda.getId()).thenReturn(9L);
        when(venda.getEmpresa()).thenReturn(empresa);
        when(venda.getDesconto()).thenReturn(d("0.01"));
        var primeiro = item(venda, 20L, 0, "1.00");
        var segundo = item(venda, 21L, 1, "1.00");
        when(venda.getItens()).thenReturn(List.of(primeiro, segundo));

        var agregado = CalculoDevolucao.preparar(empresa, venda, mock(UsuarioEntity.class),
                mock(SessaoCaixaEntity.class), UUID.randomUUID(), "a".repeat(64), "Motivo",
                List.of(new CalculoDevolucao.LinhaSolicitada(segundo, d("1"), d("0"),
                        CondicaoItemDevolucao.PROPRIO_PARA_REVENDA)),
                new CalculoDevolucao.Destinos(d("0.00"), d("1.00"), MeioReembolsoDevolucao.DINHEIRO, d("0.00"), d("0.00")));

        assertEquals(d("1.00"), agregado.getValorReembolso());
        assertEquals(d("0.00"), agregado.getValorAbatimento());
        assertEquals(d("0.00"), agregado.getValorCredito());
        assertEquals(d("0.00"), agregado.getValorRestauracao());
        assertEquals(1, agregado.getItens().size());
        assertEquals(d("1.00"), agregado.getItens().get(0).getValorElegivel());
    }

    private static ItemVendaEntity item(VendaEntity venda, long id, int ordem, String subtotal) {
        var item = mock(ItemVendaEntity.class);
        when(item.getId()).thenReturn(id);
        when(item.getVenda()).thenReturn(venda);
        when(item.getOrdem()).thenReturn(ordem);
        when(item.getSubtotal()).thenReturn(d(subtotal));
        when(item.getQuantidade()).thenReturn(d("1"));
        return item;
    }
}
