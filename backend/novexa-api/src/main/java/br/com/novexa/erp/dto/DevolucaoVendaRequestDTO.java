package br.com.novexa.erp.dto;

import br.com.novexa.erp.entity.CondicaoItemDevolucao;
import br.com.novexa.erp.entity.MeioReembolsoDevolucao;
import java.math.BigDecimal;
import java.util.List;
import java.util.UUID;

public record DevolucaoVendaRequestDTO(Long vendaId, UUID chaveRequisicao, Long sessaoCaixaId,
        String motivo, List<Item> itens,
        BigDecimal valorReembolso, MeioReembolsoDevolucao meioReembolso, BigDecimal valorCredito) {
    public record Item(Long itemVendaId, BigDecimal quantidade, CondicaoItemDevolucao condicao) { }
}
