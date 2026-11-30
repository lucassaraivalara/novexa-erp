package br.com.novexa.erp.dto;

import jakarta.validation.constraints.NotNull;

public record PublicacaoProdutoLojaRequestDTO(@NotNull Boolean publicado, Boolean confirmarAvisos) {
    public PublicacaoProdutoLojaRequestDTO(Boolean publicado) { this(publicado, false); }
}
