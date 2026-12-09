package br.com.novexa.erp.dto;

import jakarta.validation.constraints.NotNull;

import java.math.BigDecimal;

public class MovimentacaoEstoqueRequestDTO {

    @NotNull(message = "Produto é obrigatório.")
    @jakarta.validation.constraints.Positive
    private Long produtoId;

    @NotNull(message = "Quantidade é obrigatória.")
    @jakarta.validation.constraints.DecimalMin("0")
    @jakarta.validation.constraints.Digits(integer = 16, fraction = 3)
    private BigDecimal quantidade;

    @jakarta.validation.constraints.Size(max = 255) private String motivo;

    // Opcionais para clientes que precisam rejeitar ajuste baseado em saldo desatualizado.
    @jakarta.validation.constraints.DecimalMin("0")
    @jakarta.validation.constraints.Digits(integer = 16, fraction = 3)
    private BigDecimal saldoEsperado;

    @jakarta.validation.constraints.PositiveOrZero
    private Long ultimaMovimentacaoIdEsperada;

    public MovimentacaoEstoqueRequestDTO() {
    }

    public Long getProdutoId() {
        return produtoId;
    }

    public void setProdutoId(Long produtoId) {
        this.produtoId = produtoId;
    }

    public BigDecimal getQuantidade() {
        return quantidade;
    }

    public void setQuantidade(BigDecimal quantidade) {
        this.quantidade = quantidade;
    }

    public String getMotivo() {
        return motivo;
    }

    public void setMotivo(String motivo) {
        this.motivo = motivo;
    }

    public BigDecimal getSaldoEsperado() { return saldoEsperado; }
    public void setSaldoEsperado(BigDecimal saldoEsperado) { this.saldoEsperado = saldoEsperado; }
    public Long getUltimaMovimentacaoIdEsperada() { return ultimaMovimentacaoIdEsperada; }
    public void setUltimaMovimentacaoIdEsperada(Long ultimaMovimentacaoIdEsperada) { this.ultimaMovimentacaoIdEsperada = ultimaMovimentacaoIdEsperada; }
}
