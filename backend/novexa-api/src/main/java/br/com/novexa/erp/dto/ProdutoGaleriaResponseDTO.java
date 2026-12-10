package br.com.novexa.erp.dto;

import java.util.List;
import java.util.UUID;

public record ProdutoGaleriaResponseDTO(Long produtoId, int total, List<Imagem> imagens) {
    public record Imagem(UUID id, String url, int posicao, boolean principal, Long tamanhoBytes) { }
}
