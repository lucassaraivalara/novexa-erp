package br.com.novexa.erp.repository;

import br.com.novexa.erp.entity.ProdutoImagemEntity;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface ProdutoImagemRepository extends JpaRepository<ProdutoImagemEntity, UUID> {
    List<ProdutoImagemEntity> findAllByEmpresaIdAndProduto_IdOrderByPosicaoAsc(Long empresaId, Long produtoId);

    Optional<ProdutoImagemEntity> findByIdAndEmpresaIdAndProduto_Id(UUID id, Long empresaId, Long produtoId);

    Optional<ProdutoImagemEntity> findFirstByEmpresaIdAndProduto_IdAndPosicao(Long empresaId, Long produtoId,
                                                                                short posicao);

    @org.springframework.data.jpa.repository.EntityGraph(attributePaths = "produto")
    Optional<ProdutoImagemEntity> findWithProdutoById(UUID id);

    boolean existsByObjetoPath(String objetoPath);
}
