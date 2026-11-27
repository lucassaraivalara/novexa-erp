package br.com.novexa.erp.repository;

import br.com.novexa.erp.entity.ProdutoImagemLimpezaPendenteEntity;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

public interface ProdutoImagemLimpezaPendenteRepository
        extends JpaRepository<ProdutoImagemLimpezaPendenteEntity, Long> {
    Optional<ProdutoImagemLimpezaPendenteEntity> findByChaveObjeto(String chaveObjeto);

    List<ProdutoImagemLimpezaPendenteEntity> findTop25ByProximaTentativaEmLessThanEqualOrderByCriadaEmAsc(
            LocalDateTime agora, Pageable pageable);
}
