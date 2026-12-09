package br.com.novexa.erp.dto;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

public record ProdutoHistoricoPrecoResponseDTO(
        Long produtoId,
        String produtoNome,
        String codigoInterno,
        BigDecimal precoCustoAtual,
        BigDecimal precoVendaAtual,
        LocalDateTime ultimaAlteracaoEm,
        PaginaResponseDTO<Item> historico
) {
    public record Item(
            Long id,
            String tipo,
            BigDecimal valorAnterior,
            BigDecimal valorNovo,
            BigDecimal variacaoPercentual,
            LocalDateTime dataHora,
            String usuario,
            String origem,
            String motivo,
            List<ComponenteResponsavel> componentesResponsaveis
    ) { }

    public record ComponenteResponsavel(Long id, String nome) { }
}
