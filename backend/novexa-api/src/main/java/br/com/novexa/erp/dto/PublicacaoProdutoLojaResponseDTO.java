package br.com.novexa.erp.dto;

import br.com.novexa.erp.service.DisponibilidadeLojaVirtualService;
import java.math.BigDecimal;

public record PublicacaoProdutoLojaResponseDTO(Long produtoId, String nome, String imagemUrl,
        String codigoInterno, String codigoBarras, String unidadeMedida, BigDecimal precoVenda, boolean publicado,
        boolean exposicaoPermitida, String motivo, DisponibilidadeLojaVirtualService.Resultado disponibilidade,
        Long categoriaId, String categoriaNome) { }
