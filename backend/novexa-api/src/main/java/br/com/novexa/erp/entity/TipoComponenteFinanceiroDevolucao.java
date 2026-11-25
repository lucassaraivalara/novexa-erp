package br.com.novexa.erp.entity;

// Destinos compensatórios de uma devolução; a soma fecha o valor reconhecido.
// RESTAURACAO_CREDITO é derivado do crédito consumido pela venda original.
public enum TipoComponenteFinanceiroDevolucao {
    ABATIMENTO_DIVIDA,
    REEMBOLSO,
    CREDITO,
    RESTAURACAO_CREDITO
}
