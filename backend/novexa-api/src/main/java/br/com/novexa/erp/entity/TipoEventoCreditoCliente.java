package br.com.novexa.erp.entity;

// Eventos imutáveis do ledger de crédito do cliente; saldo é sempre derivado.
public enum TipoEventoCreditoCliente {
    EMISSAO,
    CONSUMO,
    RESTAURACAO,
    COMPENSACAO
}
