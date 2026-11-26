package br.com.novexa.erp.service;

import org.junit.jupiter.api.Test;

import java.math.BigDecimal;

import static org.assertj.core.api.Assertions.assertThat;

class PoliticaQuantidadeProdutoTest {
    @Test void unidadesDeContagemEUnidadesDesconhecidasExigemInteiros() {
        for (var unidade : new String[]{"UN", "CX", "PCT", "UND", "un", "CODIGO-LEGADO"}) {
            assertThat(PoliticaQuantidadeProduto.admiteQuantidade(unidade, new BigDecimal("3.000"))).isTrue();
            assertThat(PoliticaQuantidadeProduto.admiteQuantidade(unidade, new BigDecimal("0.500"))).isFalse();
        }
    }

    @Test void unidadesMetricasReconhecidasAceitamAteTresCasas() {
        for (var unidade : new String[]{"KG", "G", "L", "ML", "M"}) {
            assertThat(PoliticaQuantidadeProduto.admiteQuantidade(unidade, new BigDecimal("0.125"))).isTrue();
        }
        assertThat(PoliticaQuantidadeProduto.admiteQuantidade("KG", new BigDecimal("0.0001"))).isTrue();
        assertThat(PoliticaQuantidadeProduto.admiteQuantidade("UN", null)).isFalse();
    }
}
