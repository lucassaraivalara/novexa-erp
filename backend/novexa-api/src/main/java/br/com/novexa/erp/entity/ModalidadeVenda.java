package br.com.novexa.erp.entity;

/** Modalidade independente da unidade de medida e do controle de estoque. */
public enum ModalidadeVenda {
    INTEIRA,
    FRACIONADA;

    public boolean admite(java.math.BigDecimal quantidade) {
        return this == FRACIONADA || quantidade.stripTrailingZeros().scale() <= 0;
    }
}
