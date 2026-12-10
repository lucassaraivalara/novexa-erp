package br.com.novexa.erp.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record ProdutoImagemRetiradaEmergencialRequestDTO(
        @NotBlank @Size(max = 255) String motivo) { }
