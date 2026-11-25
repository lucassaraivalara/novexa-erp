package br.com.novexa.erp.repository;

import br.com.novexa.erp.entity.CreditoClienteEventoEntity;
import br.com.novexa.erp.entity.TipoEventoCreditoCliente;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import java.math.BigDecimal;
import java.util.List;
import java.util.UUID;

public interface CreditoClienteEventoRepository extends JpaRepository<CreditoClienteEventoEntity, Long> {
    @Query("select coalesce(sum(case when e.tipo in ("
            + "br.com.novexa.erp.entity.TipoEventoCreditoCliente.EMISSAO, "
            + "br.com.novexa.erp.entity.TipoEventoCreditoCliente.RESTAURACAO) "
            + "then e.valor else -e.valor end), 0) "
            + "from CreditoClienteEventoEntity e where e.cliente.id = :clienteId and e.empresa.id = :empresaId")
    BigDecimal saldoDisponivel(Long clienteId, Long empresaId);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select e from CreditoClienteEventoEntity e where e.cliente.id = :clienteId "
            + "and e.empresa.id = :empresaId order by e.id")
    List<CreditoClienteEventoEntity> bloquearEventos(Long clienteId, Long empresaId);

    @Query("select e from CreditoClienteEventoEntity e where e.vendaDestino.id = :vendaId "
            + "and e.empresa.id = :empresaId and e.tipo in ("
            + "br.com.novexa.erp.entity.TipoEventoCreditoCliente.CONSUMO, "
            + "br.com.novexa.erp.entity.TipoEventoCreditoCliente.RESTAURACAO) order by e.id")
    List<CreditoClienteEventoEntity> consumosERestauracoesDaVenda(Long vendaId, Long empresaId);

    boolean existsByEmpresaIdAndChaveRequisicao(Long empresaId, UUID chaveRequisicao);

    boolean existsByEmpresaIdAndEventoOrigemIdAndTipo(Long empresaId, Long eventoOrigemId,
            TipoEventoCreditoCliente tipo);

    @Query("select e from CreditoClienteEventoEntity e where e.cliente.id = :clienteId "
            + "and e.empresa.id = :empresaId order by e.dataHora desc, e.id desc")
    org.springframework.data.domain.Page<CreditoClienteEventoEntity> listarPorCliente(
            Long clienteId, Long empresaId, org.springframework.data.domain.Pageable pageable);
}
