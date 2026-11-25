package br.com.novexa.erp.entity;

// Meio efetivamente escolhido para restituir o cliente na devolução.
// Independente da forma de pagamento original; não comprova liquidação por si só.
public enum MeioReembolsoDevolucao {
    DINHEIRO,
    PIX,
    CARTAO_DEBITO,
    CARTAO_CREDITO
}
