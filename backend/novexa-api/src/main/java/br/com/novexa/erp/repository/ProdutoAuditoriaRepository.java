package br.com.novexa.erp.repository;

import br.com.novexa.erp.entity.ProdutoAuditoriaEntity;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import java.util.List;
import java.util.Optional;

public interface ProdutoAuditoriaRepository extends JpaRepository<ProdutoAuditoriaEntity, Long> {
    List<ProdutoAuditoriaEntity> findByEmpresaIdAndProdutoIdOrderByDataHoraDescIdDesc(Long empresaId, Long produtoId);

    List<ProdutoAuditoriaEntity> findAllByEmpresa_IdAndProduto_IdAndCampoAndValorNovo(
            Long empresaId, Long produtoId, String campo, String valorNovo);

    boolean existsByEmpresa_IdAndProduto_IdAndCampoAndValorAnteriorAndValorNovo(
            Long empresaId, Long produtoId, String campo, String valorAnterior, String valorNovo);

    @Query(value = """
            select a from ProdutoAuditoriaEntity a
            join fetch a.usuario
            where a.empresa.id = :empresaId and a.produto.id = :produtoId
                and a.origem is not null and a.campo in :campos
            """,
            countQuery = """
            select count(a) from ProdutoAuditoriaEntity a
            where a.empresa.id = :empresaId and a.produto.id = :produtoId
                and a.origem is not null and a.campo in :campos
            """)
    Page<ProdutoAuditoriaEntity> listarHistoricoPrecos(
            @Param("empresaId") Long empresaId,
            @Param("produtoId") Long produtoId,
            @Param("campos") List<String> campos,
            Pageable pageable);

    Optional<ProdutoAuditoriaEntity> findFirstByEmpresaIdAndProdutoIdAndOrigemIsNotNullAndCampoInOrderByDataHoraDescIdDesc(
            Long empresaId, Long produtoId, List<String> campos);
}
