package br.com.novexa.erp.repository;

import br.com.novexa.erp.entity.ContaReceberCompensacaoEntity;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import java.math.BigDecimal;

public interface ContaReceberCompensacaoRepository extends JpaRepository<ContaReceberCompensacaoEntity, Long> {
    @Query("select coalesce(sum(c.valor), 0) from ContaReceberCompensacaoEntity c "
            + "where c.contaReceber.id = :contaReceberId and c.empresa.id = :empresaId")
    BigDecimal somarCompensado(Long contaReceberId, Long empresaId);
}
