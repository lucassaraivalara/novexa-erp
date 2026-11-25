package br.com.novexa.erp.dto;

import br.com.novexa.erp.entity.SituacaoDevolucao;
import java.math.BigDecimal;
import java.util.List;

public record DevolucaoVendaElegibilidadeDTO(Long vendaId, boolean elegivel,
        List<String> bloqueios, SituacaoDevolucao situacaoDevolucao, BigDecimal valorDividaPendente,
        BigDecimal valorCreditoConsumido, Long clienteId, List<Item> itens) {
    public record Item(Long itemVendaId, String produto, BigDecimal quantidadeOriginal,
            BigDecimal quantidadeDevolvida, BigDecimal quantidadeRestante,
            BigDecimal valorElegivelOriginal, BigDecimal valorDevolvido, BigDecimal valorRestante) { }
}
