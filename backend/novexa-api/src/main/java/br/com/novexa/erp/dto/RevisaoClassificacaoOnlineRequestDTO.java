package br.com.novexa.erp.dto;

import br.com.novexa.erp.entity.ClassificacaoOnline;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public record RevisaoClassificacaoOnlineRequestDTO(
        @NotNull ClassificacaoOnline classificacao,
        @NotBlank @Size(min = 20, max = 1000) String justificativa) { }
