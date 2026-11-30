package br.com.novexa.erp.dto;

import java.util.List;

public record PublicacaoProdutoLojaResultadoDTO(Long produtoId, boolean sucesso, Boolean publicado,
                                               boolean alterado, String motivo,
                                               List<PendenciaPublicacaoLojaDTO> pendencias) {
    public PublicacaoProdutoLojaResultadoDTO(Long produtoId, boolean sucesso, Boolean publicado,
                                             boolean alterado, String motivo) {
        this(produtoId, sucesso, publicado, alterado, motivo, List.of());
    }
}
