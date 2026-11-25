package br.com.novexa.erp.repository;

import br.com.novexa.erp.entity.ReembolsoExternoDevolucaoEntity;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import java.util.Optional;

public interface ReembolsoExternoDevolucaoRepository extends JpaRepository<ReembolsoExternoDevolucaoEntity, Long> {
    @Query("select r from ReembolsoExternoDevolucaoEntity r "
            + "where r.id = :id and r.empresa.id = :empresaId")
    Optional<ReembolsoExternoDevolucaoEntity> findByIdAndEmpresaId(Long id, Long empresaId);
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select r from ReembolsoExternoDevolucaoEntity r "
            + "where r.id = :id and r.empresa.id = :empresaId")
    Optional<ReembolsoExternoDevolucaoEntity> buscarParaConfirmar(Long id, Long empresaId);
}
