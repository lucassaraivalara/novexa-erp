package br.com.novexa.erp.dto;

public record PublicacaoProdutoLojaResultadoDTO(Long produtoId, boolean sucesso, Boolean publicado,
                                               boolean alterado, String motivo) { }
