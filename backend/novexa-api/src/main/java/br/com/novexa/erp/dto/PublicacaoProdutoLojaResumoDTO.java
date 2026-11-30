package br.com.novexa.erp.dto;

public record PublicacaoProdutoLojaResumoDTO(long publicados, long naoPublicados,
                                             long comAvisosOuBloqueios, long semImagem) { }
