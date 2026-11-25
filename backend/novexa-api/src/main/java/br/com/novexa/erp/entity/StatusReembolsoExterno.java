package br.com.novexa.erp.entity;

// Obrigação de reembolso externo: pedido não é confirmação.
// Sem efeito financeiro reconhecido antes de CONFIRMADO com evidência.
public enum StatusReembolsoExterno {
    PENDENTE,
    CONFIRMADO,
    REJEITADO
}
