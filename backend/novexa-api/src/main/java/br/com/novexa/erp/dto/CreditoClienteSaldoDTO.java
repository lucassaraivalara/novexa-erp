package br.com.novexa.erp.dto;

import java.math.BigDecimal;

public record CreditoClienteSaldoDTO(Long clienteId, BigDecimal saldoDisponivel) { }
