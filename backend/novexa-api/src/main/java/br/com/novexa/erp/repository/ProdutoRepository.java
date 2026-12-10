package br.com.novexa.erp.repository;

import br.com.novexa.erp.entity.ProdutoEntity;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

import jakarta.persistence.LockModeType;

public interface ProdutoRepository extends JpaRepository<ProdutoEntity, Long> {

    boolean existsByImagemPath(String imagemPath);

    boolean existsByMarcaIdAndEmpresaId(Long marcaId, Long empresaId);

    @org.springframework.data.jpa.repository.EntityGraph(attributePaths = {"fornecedorPrincipal", "categoria", "subcategoria.categoria", "marca"})
    @Query("""
            select p from ProdutoEntity p where p.empresa.id = :empresaId
              and (:ativo is null or p.ativo = :ativo)
              and (:busca is null or
                ((:campo is null or :campo = 'nome') and lower(p.nome) like lower(concat('%', :busca, '%')))
                or ((:campo is null or :campo = 'codigoInterno') and lower(p.codigoInterno) like lower(concat('%', :busca, '%')))
                or ((:campo is null or :campo = 'codigoBarras') and lower(p.codigoBarras) like lower(concat('%', :busca, '%'))))
              and (:categoriaId is null or p.categoria.id = :categoriaId)
              and (:subcategoriaId is null or p.subcategoria.id = :subcategoriaId)
              and (:marcaId is null or p.marca.id = :marcaId)
              and (:estoque is null
                or (:estoque = 'baixo' and p.controlaEstoque = true and p.saldoDisponivel > 0 and p.saldoDisponivel <= p.estoqueMinimo)
                or (:estoque = 'zerado' and p.controlaEstoque = true and p.saldoDisponivel = 0)
                or (:estoque = 'negativo' and p.controlaEstoque = true and p.saldoDisponivel < 0)
                or (:estoque = 'normal' and p.controlaEstoque = true and p.saldoDisponivel > p.estoqueMinimo)
                or (:estoque = 'semControle' and p.controlaEstoque = false))
            """)
    org.springframework.data.domain.Page<ProdutoEntity> listarPagina(Long empresaId, Boolean ativo,
            String busca, String campo, String estoque, Long categoriaId, Long subcategoriaId, Long marcaId, org.springframework.data.domain.Pageable pageable);

    @org.springframework.data.jpa.repository.EntityGraph(attributePaths = {"fornecedorPrincipal", "categoria", "subcategoria.categoria", "marca"})
    List<ProdutoEntity> findAllByEmpresaIdOrderByNomeAsc(Long empresaId);
    @org.springframework.data.jpa.repository.EntityGraph(attributePaths = {"fornecedorPrincipal", "categoria", "subcategoria.categoria", "marca"})
    List<ProdutoEntity> findAllByEmpresaIdAndAtivoTrueOrderByNomeAscIdAsc(Long empresaId);

    @org.springframework.data.jpa.repository.EntityGraph(attributePaths = {"fornecedorPrincipal", "categoria", "subcategoria.categoria", "marca"})
    Optional<ProdutoEntity> findByIdAndEmpresaId(Long id, Long empresaId);
    Optional<ProdutoEntity> findByEmpresaIdAndCodigoBarrasAndAtivoTrue(Long empresaId, String codigoBarras);

    @Query("""
            select count(produto)
            from ProdutoEntity produto
            where produto.empresa.id = :empresaId
              and produto.ativo = true
              and produto.controlaEstoque = true
              and produto.saldoDisponivel <= produto.estoqueMinimo
            """)
    long contarEstoqueBaixo(@Param("empresaId") Long empresaId);

    @Query("""
            select count(produto)
            from ProdutoEntity produto
            where produto.empresa.id = :empresaId
              and produto.ativo = true
              and produto.controlaEstoque = true
              and produto.saldoDisponivel < 0
            """)
    long contarEstoqueNegativo(@Param("empresaId") Long empresaId);

    boolean existsByEmpresaIdAndCodigoInterno(Long empresaId, String codigoInterno);

    boolean existsByEmpresaIdAndCodigoInternoAndIdNot(
            Long empresaId,
            String codigoInterno,
            Long id
    );

    boolean existsByEmpresaIdAndCodigoBarras(Long empresaId, String codigoBarras);

    boolean existsByEmpresaIdAndCodigoBarrasAndIdNot(
            Long empresaId,
            String codigoBarras,
            Long id
    );

    @org.springframework.data.jpa.repository.EntityGraph(attributePaths = {"fornecedorPrincipal", "categoria", "subcategoria.categoria", "marca"})
    @Query("""
            select produto
            from ProdutoEntity produto
            where produto.empresa.id = :empresaId
              and produto.ativo = true
              and (
                    lower(produto.nome) like lower(concat('%', :termo, '%'))
                    or lower(produto.codigoInterno) = lower(:termo)
                    or lower(produto.codigoInterno) like lower(concat('%', :termo, '%'))
                    or produto.codigoBarras = :termo
              )
            order by case when produto.codigoBarras = :termo
                or lower(produto.codigoInterno) = lower(:termo) then 0 else 1 end,
                produto.nome asc, produto.id asc
            """)
    List<ProdutoEntity> buscarPorTermo(
            @Param("empresaId") Long empresaId,
            @Param("termo") String termo,
            org.springframework.data.domain.Pageable pageable
    );

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select p from ProdutoEntity p where p.id = :id and p.empresa.id = :empresaId")
    Optional<ProdutoEntity> findByIdAndEmpresaIdWithLock(@Param("id") Long id, @Param("empresaId") Long empresaId);

    @Lock(LockModeType.PESSIMISTIC_READ)
    @Query("select p from ProdutoEntity p where p.id = :id and p.empresa.id = :empresaId")
    Optional<ProdutoEntity> findByIdAndEmpresaIdWithReadLock(@Param("id") Long id,
                                                              @Param("empresaId") Long empresaId);
}
