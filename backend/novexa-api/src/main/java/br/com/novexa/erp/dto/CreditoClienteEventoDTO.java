package br.com.novexa.erp.dto;

import br.com.novexa.erp.entity.CreditoClienteEventoEntity;
import br.com.novexa.erp.entity.TipoEventoCreditoCliente;
import java.math.BigDecimal;
import java.time.LocalDateTime;

public record CreditoClienteEventoDTO(Long id, TipoEventoCreditoCliente tipo, BigDecimal valor,
        Long vendaOrigemId, Long vendaDestinoId, Long devolucaoId, LocalDateTime dataHora, String operador) {
    public static CreditoClienteEventoDTO de(CreditoClienteEventoEntity e) {
        return new CreditoClienteEventoDTO(e.getId(), e.getTipo(), e.getValor(),
                e.getVendaOrigem() == null ? null : e.getVendaOrigem().getId(),
                e.getVendaDestino() == null ? null : e.getVendaDestino().getId(),
                e.getDevolucao() == null ? null : e.getDevolucao().getId(),
                e.getDataHora(), e.getOperador().getNomeUsuario());
    }
}
