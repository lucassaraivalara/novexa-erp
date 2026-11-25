package br.com.novexa.erp.repository;

import br.com.novexa.erp.entity.DevolucaoComponenteFinanceiroEntity;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import java.util.List;

public interface DevolucaoComponenteFinanceiroRepository
        extends JpaRepository<DevolucaoComponenteFinanceiroEntity, Long> {
    @Query("select c from DevolucaoComponenteFinanceiroEntity c "
            + "where c.devolucao.id = :devolucaoId and c.empresa.id = :empresaId order by c.id")
    List<DevolucaoComponenteFinanceiroEntity> listarPorDevolucao(Long devolucaoId, Long empresaId);
}
