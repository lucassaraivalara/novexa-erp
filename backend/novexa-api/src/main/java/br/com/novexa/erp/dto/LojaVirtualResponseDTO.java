package br.com.novexa.erp.dto;

import br.com.novexa.erp.entity.LojaVirtualEntity;
import br.com.novexa.erp.entity.TipoIntegracaoLoja;

import java.time.LocalDateTime;
import java.util.UUID;

public record LojaVirtualResponseDTO(
        Long id,
        UUID publicId,
        TipoIntegracaoLoja tipoIntegracao,
        String nome,
        boolean ativo,
        LocalDateTime dataCadastro,
        LocalDateTime dataAtualizacao
) {
    public static LojaVirtualResponseDTO de(LojaVirtualEntity loja) {
        return new LojaVirtualResponseDTO(
                loja.getId(),
                loja.getPublicId(),
                loja.getTipoIntegracao(),
                loja.getNome(),
                loja.isAtivo(),
                loja.getDataCadastro(),
                loja.getDataAtualizacao()
        );
    }
}
