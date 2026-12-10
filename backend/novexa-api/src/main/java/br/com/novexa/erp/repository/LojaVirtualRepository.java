package br.com.novexa.erp.repository;

import br.com.novexa.erp.entity.LojaVirtualEntity;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface LojaVirtualRepository extends JpaRepository<LojaVirtualEntity, Long> {
    @org.springframework.data.jpa.repository.Lock(jakarta.persistence.LockModeType.PESSIMISTIC_WRITE)
    @Query("select l from LojaVirtualEntity l where l.id=:id and l.empresa.id=:empresaId")
    Optional<LojaVirtualEntity> buscarComLock(@Param("id") Long id, @Param("empresaId") Long empresaId);

    List<LojaVirtualEntity> findAllByEmpresaIdOrderByNomeAscIdAsc(Long empresaId);

    @Query("""
            select loja from LojaVirtualEntity loja
            where loja.empresa.id = :empresaId
              and (:ativo is null or loja.ativo = :ativo)
            """)
    Page<LojaVirtualEntity> listarPorEmpresa(
            @Param("empresaId") Long empresaId,
            @Param("ativo") Boolean ativo,
            Pageable pageable
    );

    Optional<LojaVirtualEntity> findByIdAndEmpresaId(Long id, Long empresaId);

    Optional<LojaVirtualEntity> findByPublicId(UUID publicId);

    @org.springframework.data.jpa.repository.EntityGraph(attributePaths = "empresa")
    Optional<LojaVirtualEntity> findByPublicIdAndAtivoTrue(UUID publicId);

    @org.springframework.data.jpa.repository.Lock(jakarta.persistence.LockModeType.PESSIMISTIC_READ)
    @org.springframework.data.jpa.repository.EntityGraph(attributePaths = "empresa")
    @Query("select loja from LojaVirtualEntity loja where loja.publicId = :publicId and loja.ativo = true")
    Optional<LojaVirtualEntity> findByPublicIdAndAtivoTrueWithReadLock(
            @Param("publicId") UUID publicId);

    boolean existsByPublicId(UUID publicId);
}
