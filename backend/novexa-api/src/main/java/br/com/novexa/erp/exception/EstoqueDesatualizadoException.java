package br.com.novexa.erp.exception;

import java.math.BigDecimal;

public class EstoqueDesatualizadoException extends RuntimeException {
    private final BigDecimal saldoAtual;
    private final Long ultimaMovimentacaoId;

    public EstoqueDesatualizadoException(BigDecimal saldoAtual, Long ultimaMovimentacaoId) {
        super("O estoque foi movimentado desde a leitura. Revise o saldo atual antes de confirmar novamente.");
        this.saldoAtual = saldoAtual;
        this.ultimaMovimentacaoId = ultimaMovimentacaoId;
    }

    public BigDecimal getSaldoAtual() { return saldoAtual; }
    public Long getUltimaMovimentacaoId() { return ultimaMovimentacaoId; }
}
