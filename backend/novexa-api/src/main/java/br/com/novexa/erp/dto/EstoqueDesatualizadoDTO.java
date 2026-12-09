package br.com.novexa.erp.dto;

import java.math.BigDecimal;

public record EstoqueDesatualizadoDTO(
        String codigo,
        String detail,
        BigDecimal saldoAtual,
        Long ultimaMovimentacaoId) { }
