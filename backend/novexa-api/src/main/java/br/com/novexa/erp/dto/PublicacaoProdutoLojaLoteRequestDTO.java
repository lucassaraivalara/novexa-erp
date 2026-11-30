package br.com.novexa.erp.dto;

import jakarta.validation.constraints.*;
import java.util.List;

public record PublicacaoProdutoLojaLoteRequestDTO(
        @NotEmpty @Size(max=100) List<@NotNull @Positive Long> produtoIds,
        @NotNull Boolean publicado,
        Boolean confirmarAvisos) {
    public PublicacaoProdutoLojaLoteRequestDTO(List<Long> produtoIds, Boolean publicado) {
        this(produtoIds, publicado, false);
    }
}
