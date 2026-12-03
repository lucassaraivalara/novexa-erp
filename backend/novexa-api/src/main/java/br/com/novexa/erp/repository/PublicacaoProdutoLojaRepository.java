package br.com.novexa.erp.repository;

import br.com.novexa.erp.entity.PublicacaoProdutoLojaEntity;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface PublicacaoProdutoLojaRepository extends JpaRepository<PublicacaoProdutoLojaEntity, Long> {
    @org.springframework.data.jpa.repository.EntityGraph(attributePaths = {"produto.empresa", "produto.marca", "produto.categoria"})
    @org.springframework.data.jpa.repository.Query("""
            select publicacao
            from PublicacaoProdutoLojaEntity publicacao
            where publicacao.empresa.id = :empresaId
              and publicacao.loja.id = :lojaId
              and publicacao.publicado = true
              and publicacao.produto.ativo = true
            order by publicacao.produto.nome asc, publicacao.produto.id asc
            """)
    List<PublicacaoProdutoLojaEntity> listarCatalogoPublicado(
            @org.springframework.data.repository.query.Param("empresaId") Long empresaId,
            @org.springframework.data.repository.query.Param("lojaId") Long lojaId);

    List<PublicacaoProdutoLojaEntity> findAllByEmpresa_IdAndProduto_IdOrderByLoja_IdAsc(Long empresaId, Long produtoId);
    boolean existsByEmpresa_IdAndProduto_IdAndPublicadoTrue(Long empresaId, Long produtoId);

    @org.springframework.data.jpa.repository.Query("""
            select p from ProdutoEntity p join fetch p.empresa left join fetch p.categoria
            where p.empresa.id = :empresaId
              and (:busca = '' or lower(p.nome) like lower(concat('%', :busca, '%'))
                   or lower(coalesce(p.codigoInterno, '')) like lower(concat('%', :busca, '%'))
                   or lower(coalesce(p.codigoBarras, '')) like lower(concat('%', :busca, '%')))
              and (
                :situacao = 'TODOS'
                or (:situacao = 'PUBLICADOS' and exists (
                    select pub.id from PublicacaoProdutoLojaEntity pub
                    where pub.empresa.id = :empresaId and pub.loja.id = :lojaId
                      and pub.produto.id = p.id and pub.publicado = true))
                or (:situacao = 'DISPONIVEIS' and not exists (
                    select pub.id from PublicacaoProdutoLojaEntity pub
                    where pub.empresa.id = :empresaId and pub.loja.id = :lojaId
                      and pub.produto.id = p.id and pub.publicado = true)
                    and p.ativo = true and p.precoVenda > 0 and p.composto = false)
                or (:situacao = 'PENDENTES' and (p.ativo = false or p.precoVenda is null or p.precoVenda <= 0
                    or p.composto = true or not exists (
                        select lojaPendente.id from LojaVirtualEntity lojaPendente
                        where lojaPendente.id = :lojaId and lojaPendente.empresa.id = :empresaId and lojaPendente.ativo = true)))
              )
              and (:situacao <> 'DISPONIVEIS' or exists (
                    select lojaAtiva.id from LojaVirtualEntity lojaAtiva
                    where lojaAtiva.id = :lojaId and lojaAtiva.empresa.id = :empresaId and lojaAtiva.ativo = true))
            """)
    org.springframework.data.domain.Page<br.com.novexa.erp.entity.ProdutoEntity> listarProdutos(
            @org.springframework.data.repository.query.Param("empresaId") Long empresaId,
            @org.springframework.data.repository.query.Param("lojaId") Long lojaId,
            @org.springframework.data.repository.query.Param("busca") String busca,
            @org.springframework.data.repository.query.Param("situacao") String situacao,
            org.springframework.data.domain.Pageable pageable);

    List<PublicacaoProdutoLojaEntity> findByEmpresa_IdAndLoja_IdAndProduto_IdIn(Long empresaId, Long lojaId, List<Long> produtoIds);

    List<PublicacaoProdutoLojaEntity> findAllByEmpresa_IdAndLoja_IdOrderByProduto_IdAsc(
            Long empresaId,
            Long lojaId
    );

    Optional<PublicacaoProdutoLojaEntity> findByEmpresa_IdAndLoja_IdAndProduto_Id(
            Long empresaId,
            Long lojaId,
            Long produtoId
    );

    @org.springframework.data.jpa.repository.EntityGraph(attributePaths = {"produto", "produto.empresa"})
    List<PublicacaoProdutoLojaEntity> findByEmpresa_IdAndLoja_IdAndProductRefIn(
            Long empresaId, Long lojaId, List<String> productRefs);

    boolean existsByEmpresa_IdAndLoja_IdAndProduto_Id(Long empresaId, Long lojaId, Long produtoId);
}
