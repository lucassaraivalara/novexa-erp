package br.com.novexa.erp.repository;

import br.com.novexa.erp.entity.*;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.orm.jpa.DataJpaTest;
import org.springframework.boot.test.autoconfigure.orm.jpa.TestEntityManager;
import static org.assertj.core.api.Assertions.assertThat;

@DataJpaTest(properties = {"spring.jpa.hibernate.ddl-auto=create-drop", "spring.flyway.enabled=false"})
class ModalidadeVendaPersistenceTest {
    @Autowired TestEntityManager em;

    @Test void persisteAsDuasModalidadesELegadoSemModificarSaldo() {
        var empresa = new EmpresaEntity();
        empresa.setRazaoSocial("Modalidade"); empresa.setCnpj("11222333000181");
        empresa.getCadastro().setRegimeTributario(RegimeTributario.SIMPLES_NACIONAL);
        em.persistAndFlush(empresa);
        for (var modalidade : new ModalidadeVenda[]{null, ModalidadeVenda.INTEIRA, ModalidadeVenda.FRACIONADA}) {
            var produto = new ProdutoEntity();
            produto.setEmpresa(empresa); produto.setNome("Teste"); produto.setUnidadeMedida("KG");
            produto.setPrecoVenda(java.math.BigDecimal.ONE);
            produto.setEstoqueAtual(new java.math.BigDecimal("1.250"));
            produto.setModalidadeVenda(modalidade);
            em.persistAndFlush(produto);
            var id = produto.getId();
            em.clear();
            var lido = em.find(ProdutoEntity.class, id);
            assertThat(lido.getModalidadeVenda()).isEqualTo(modalidade);
            assertThat(lido.getEstoqueAtual()).isEqualByComparingTo("1.250");
            empresa = em.find(EmpresaEntity.class, empresa.getId());
        }
    }
}
