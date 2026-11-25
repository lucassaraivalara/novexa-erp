package br.com.novexa.erp.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record LojaVirtualAtualizarRequestDTO(
        @NotBlank @Size(max = 120) String nome
) {
}
