package br.com.novexa.erp.dto;

import jakarta.validation.constraints.NotNull;

public record LojaVirtualSituacaoRequestDTO(
        @NotNull Boolean ativo
) {
}
