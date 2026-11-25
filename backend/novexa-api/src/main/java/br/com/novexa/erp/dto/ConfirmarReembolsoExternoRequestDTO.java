package br.com.novexa.erp.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record ConfirmarReembolsoExternoRequestDTO(
        @NotBlank @Size(max = 500) String evidencia) { }
