package br.com.novexa.erp.dto;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import jakarta.validation.constraints.*;
import java.util.List;

@JsonIgnoreProperties(ignoreUnknown = true)
public record PublicacaoProdutoLojaLoteRequestDTO(
        @NotEmpty @Size(max=100) List<@NotNull @Positive Long> produtoIds,
        @NotNull Boolean publicado) { }
