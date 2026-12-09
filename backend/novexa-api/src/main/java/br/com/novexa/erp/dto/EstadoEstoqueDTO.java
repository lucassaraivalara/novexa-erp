package br.com.novexa.erp.dto;

import java.math.BigDecimal;

public record EstadoEstoqueDTO(BigDecimal saldoAtual, Long ultimaMovimentacaoId) { }
