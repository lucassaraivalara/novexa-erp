package br.com.novexa.erp.dto;

import com.fasterxml.jackson.annotation.JsonAnySetter;
import jakarta.validation.Valid;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.math.BigDecimal;
import java.util.List;

public record ValidacaoSacolaLojaRequestDTO(
        @NotEmpty(message = "A sacola deve conter ao menos um produto.")
        @Size(max = 100, message = "A sacola pode conter no máximo 100 produtos.")
        List<@NotNull @Valid Item> itens) {

    public record Item(
            @NotBlank @Size(max = 120) String productRef,
            @NotNull @DecimalMin("1") @Digits(integer = 10, fraction = 0) @Max(Integer.MAX_VALUE)
            BigDecimal quantidade,
            @NotNull @DecimalMin("0.01") @Digits(integer = 17, fraction = 2) BigDecimal precoCatalogo) {
        @JsonAnySetter
        public void rejeitarCampoDesconhecido(String campo, Object valor) {
            throw new IllegalArgumentException("Campo não permitido na validação da sacola: " + campo);
        }
    }

    @JsonAnySetter
    public void rejeitarCampoDesconhecido(String campo, Object valor) {
        throw new IllegalArgumentException("Campo não permitido na validação da sacola: " + campo);
    }
}
