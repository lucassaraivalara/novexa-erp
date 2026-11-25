package br.com.novexa.erp.dto;

import br.com.novexa.erp.entity.TipoIntegracaoLoja;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record LojaVirtualCriarRequestDTO(
        @NotBlank @Size(max = 120) String nome,
        TipoIntegracaoLoja tipoIntegracao
) {
}
