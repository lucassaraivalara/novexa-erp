package br.com.novexa.erp.dto;

import br.com.novexa.erp.entity.CondicaoItemDevolucao;
import br.com.novexa.erp.entity.MeioReembolsoDevolucao;
import jakarta.validation.Valid;
import jakarta.validation.constraints.*;
import java.math.BigDecimal;
import java.util.List;

public record RegistrarDevolucaoVendaRequestDTO(
        @NotNull @Positive Long vendaId,
        @NotNull @Positive Long sessaoCaixaId,
        @NotBlank @Size(max = 500) String motivo,
        @NotEmpty @Size(max = 200) List<@NotNull @Valid Item> itens,
        @DecimalMin(value = "0.00") @Digits(integer = 16, fraction = 2) BigDecimal valorReembolso,
        MeioReembolsoDevolucao meioReembolso,
        @DecimalMin(value = "0.00") @Digits(integer = 16, fraction = 2) BigDecimal valorCredito) {
    public record Item(@NotNull @Positive Long itemVendaId,
            @NotNull @DecimalMin(value = "0.001") @Digits(integer = 16, fraction = 3) BigDecimal quantidade,
            @NotNull CondicaoItemDevolucao condicao) { }
}
