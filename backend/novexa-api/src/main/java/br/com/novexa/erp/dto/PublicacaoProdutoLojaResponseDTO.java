package br.com.novexa.erp.dto;

import br.com.novexa.erp.service.DisponibilidadeLojaVirtualService;
import br.com.novexa.erp.entity.ModalidadeVenda;
import java.math.BigDecimal;

public record PublicacaoProdutoLojaResponseDTO(Long produtoId, String nome, String imagemUrl,
        String codigoInterno, String codigoBarras, BigDecimal precoVenda, ModalidadeVenda modalidadeVenda, boolean publicado,
        boolean exposicaoPermitida, String motivo, DisponibilidadeLojaVirtualService.Resultado disponibilidade,
        Long categoriaId, String categoriaNome) { }
