package br.com.novexa.erp.dto;

import java.util.List;

public record PendenciaPublicacaoLojaDTO(
        String codigo,
        Categoria categoria,
        String titulo,
        String descricao,
        List<String> camposResponsaveis,
        String orientacao,
        Acao acao,
        boolean confirmavel) {

    public enum Categoria { CADASTRO, COMERCIAL, RESTRICAO, LOJA }
    public enum Acao { EDITAR_PRODUTO, ATIVAR_LOJA, REVISAR_CLASSIFICACAO, NENHUMA }

    public PendenciaPublicacaoLojaDTO(String codigo, Categoria categoria, String titulo, String descricao,
            List<String> camposResponsaveis, String orientacao, Acao acao) {
        this(codigo, categoria, titulo, descricao, camposResponsaveis, orientacao, acao, false);
    }
}
