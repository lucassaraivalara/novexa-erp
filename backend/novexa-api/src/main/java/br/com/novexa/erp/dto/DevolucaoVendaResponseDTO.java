package br.com.novexa.erp.dto;

import br.com.novexa.erp.entity.DevolucaoVendaEntity;
import br.com.novexa.erp.entity.CondicaoItemDevolucao;
import br.com.novexa.erp.entity.MeioReembolsoDevolucao;
import br.com.novexa.erp.entity.StatusReembolsoExterno;
import br.com.novexa.erp.entity.TipoComponenteFinanceiroDevolucao;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

public record DevolucaoVendaResponseDTO(Long id, Long vendaId, Long sessaoCaixaId,
        Long movimentacaoCaixaId, LocalDateTime dataHora, String motivo,
        BigDecimal valorAbatimento, BigDecimal valorReembolso, BigDecimal valorCredito, BigDecimal valorRestauracao,
        String operador, boolean comprovanteNaoFiscal, List<Item> itens, List<Componente> componentes) {
    public record Item(Long itemVendaId, String nomeProduto, BigDecimal quantidade,
                       CondicaoItemDevolucao condicao, BigDecimal valorElegivel,
                       Long movimentacaoEstoqueId) { }

    public record Componente(TipoComponenteFinanceiroDevolucao tipo, BigDecimal valor,
            MeioReembolsoDevolucao meioReembolso, Long eventoCreditoId,
            Long reembolsoExternoId, StatusReembolsoExterno statusReembolsoExterno) { }

    public static DevolucaoVendaResponseDTO de(DevolucaoVendaEntity devolucao) {
        return new DevolucaoVendaResponseDTO(devolucao.getId(), devolucao.getVenda().getId(),
                devolucao.getSessaoCaixa().getId(), devolucao.getMovimentacaoCaixaId(),
                devolucao.getDataHora(), devolucao.getMotivo(),
                devolucao.getValorAbatimento(), devolucao.getValorReembolso(), devolucao.getValorCredito(),
                devolucao.getValorRestauracao(),
                devolucao.getUsuario().getNomeUsuario(), true,
                devolucao.getItens().stream().map(i -> new Item(i.getItemVenda().getId(),
                        i.getItemVenda().getNomeProduto(), i.getQuantidade(), i.getCondicao(),
                        i.getValorElegivel(), i.getMovimentacaoEstoqueId())).toList(),
                devolucao.getComponentes().stream().map(c -> new Componente(c.getTipo(), c.getValor(),
                        c.getMeioReembolso(), c.getEventoCreditoId(),
                        c.getReembolsoExterno() != null ? c.getReembolsoExterno().getId() : null,
                        c.getReembolsoExterno() != null ? c.getReembolsoExterno().getStatus() : null)).toList());
    }
}
