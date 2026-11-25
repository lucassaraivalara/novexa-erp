package br.com.novexa.erp.repository;

import br.com.novexa.erp.entity.ItemDevolucaoVendaEntity;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.math.BigDecimal;
import java.util.List;

public interface ItemDevolucaoVendaRepository extends JpaRepository<ItemDevolucaoVendaEntity, Long> {
    List<ItemDevolucaoVendaEntity> findByDevolucaoIdAndDevolucaoEmpresaIdOrderByIdAsc(Long devolucaoId, Long empresaId);

    @Query("select coalesce(sum(i.quantidade), 0) from ItemDevolucaoVendaEntity i " +
            "where i.devolucao.empresa.id = :empresaId and i.itemVenda.id = :itemVendaId")
    BigDecimal somarQuantidadeDevolvida(@Param("empresaId") Long empresaId,
                                        @Param("itemVendaId") Long itemVendaId);

    @Query("select coalesce(sum(i.valorElegivel), 0) from ItemDevolucaoVendaEntity i " +
            "where i.devolucao.empresa.id = :empresaId and i.itemVenda.id = :itemVendaId")
    BigDecimal somarValorDevolvido(@Param("empresaId") Long empresaId,
                                   @Param("itemVendaId") Long itemVendaId);
}
