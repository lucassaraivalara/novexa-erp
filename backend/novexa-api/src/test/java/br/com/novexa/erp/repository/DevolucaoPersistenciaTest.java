package br.com.novexa.erp.repository;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.orm.jpa.DataJpaTest;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;

@DataJpaTest(showSql = false, properties = {
        "spring.jpa.hibernate.ddl-auto=create-drop", "spring.flyway.enabled=false"
})
class DevolucaoPersistenciaTest {
    @Autowired private DevolucaoVendaRepository devolucoes;
    @Autowired private ItemDevolucaoVendaRepository itens;

    @Test void inicializaMapeamentosEConsultasTenantScoped() {
        assertFalse(devolucoes.existsByVendaIdAndEmpresaId(10L, 20L));
        assertEquals(0, itens.somarQuantidadeDevolvida(20L, 30L).signum());
        assertEquals(0, itens.somarValorDevolvido(20L, 30L).signum());
    }
}
