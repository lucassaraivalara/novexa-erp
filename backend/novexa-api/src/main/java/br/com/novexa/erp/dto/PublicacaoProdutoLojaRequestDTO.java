package br.com.novexa.erp.dto;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import jakarta.validation.constraints.NotNull;

@JsonIgnoreProperties(ignoreUnknown = true)
public record PublicacaoProdutoLojaRequestDTO(@NotNull Boolean publicado) { }
