package br.com.novexa.erp.dto;

import br.com.novexa.erp.entity.DevolucaoVendaEntity;
import java.math.BigDecimal;
import java.time.LocalDateTime;

public record DevolucaoVendaResumoDTO(Long id, Long vendaId, LocalDateTime dataHora,
        String operador, String motivo, BigDecimal valorReembolso) {
    public static DevolucaoVendaResumoDTO de(DevolucaoVendaEntity d) {
        return new DevolucaoVendaResumoDTO(d.getId(), d.getVenda().getId(), d.getDataHora(),
                d.getUsuario().getNomeUsuario(), d.getMotivo(), d.getValorReembolso());
    }
}
