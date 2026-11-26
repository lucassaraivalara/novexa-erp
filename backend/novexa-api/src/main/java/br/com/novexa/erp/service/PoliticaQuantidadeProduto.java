package br.com.novexa.erp.service;

import java.math.BigDecimal;
import java.util.Locale;
import java.util.Set;

/** Regras de quantidade comercial baseadas na unidade de venda do produto. */
public final class PoliticaQuantidadeProduto {
    private static final Set<String> UNIDADES_FRACIONAVEIS = Set.of(
            "KG", "G", "GR", "GRAMA", "GRAMAS", "L", "LT", "LITRO", "LITROS", "ML", "M", "CM", "M2", "M3");

    private PoliticaQuantidadeProduto() { }

    public static boolean admiteFracao(String unidadeMedida) {
        return unidadeMedida != null && UNIDADES_FRACIONAVEIS.contains(unidadeMedida.trim().toUpperCase(Locale.ROOT));
    }

    public static boolean admiteQuantidade(String unidadeMedida, BigDecimal quantidade) {
        return quantidade != null && (admiteFracao(unidadeMedida) || quantidade.stripTrailingZeros().scale() <= 0);
    }
}
