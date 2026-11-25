package br.com.novexa.erp.repository;

import br.com.novexa.erp.entity.DevolucaoVendaEntity;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.LocalDateTime;
import java.util.Optional;
import java.util.UUID;

public interface DevolucaoVendaRepository extends JpaRepository<DevolucaoVendaEntity, Long> {
    Optional<DevolucaoVendaEntity> findByEmpresaIdAndChaveRequisicao(Long empresaId, UUID chaveRequisicao);
    Optional<DevolucaoVendaEntity> findByIdAndEmpresaId(Long id, Long empresaId);
    @EntityGraph(attributePaths = {"venda", "usuario"})
    @Query("select d from DevolucaoVendaEntity d where d.empresa.id = :empresaId " +
            "and (cast(:vendaId as Long) is null or d.venda.id = :vendaId) " +
            "and (cast(:inicio as LocalDateTime) is null or d.dataHora >= :inicio) " +
            "and (cast(:fim as LocalDateTime) is null or d.dataHora < :fim)")
    Page<DevolucaoVendaEntity> listarPorEmpresa(@Param("empresaId") Long empresaId,
            @Param("vendaId") Long vendaId, @Param("inicio") LocalDateTime inicio,
            @Param("fim") LocalDateTime fim, Pageable pageable);
    @EntityGraph(attributePaths = {"venda", "usuario", "sessaoCaixa", "itens", "itens.itemVenda"})
    @Query("select d from DevolucaoVendaEntity d where d.id = :id and d.empresa.id = :empresaId")
    Optional<DevolucaoVendaEntity> buscarDetalhePorIdAndEmpresaId(Long id, Long empresaId);
    boolean existsByVendaIdAndEmpresaId(Long vendaId, Long empresaId);
}
