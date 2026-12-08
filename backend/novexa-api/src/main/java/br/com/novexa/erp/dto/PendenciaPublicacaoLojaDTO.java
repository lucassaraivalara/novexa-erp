package br.com.novexa.erp.dto;

import com.fasterxml.jackson.annotation.JsonProperty;
import java.util.List;

public record PendenciaPublicacaoLojaDTO(
        String codigo,
        Categoria categoria,
        String titulo,
        String descricao,
        List<String> camposResponsaveis,
        String orientacao,
        Acao acao,
        boolean informativo) {

    public enum Categoria { CADASTRO, COMERCIAL, RESTRICAO, LOJA }
    public enum Acao { EDITAR_PRODUTO, ATIVAR_LOJA, CONFIRMAR_ELEGIBILIDADE, NENHUMA }

    /** Compatibilidade de leitura com o frontend 0.3.1 durante a troca coordenada dos artefatos. */
    @JsonProperty("confirmavel")
    @Deprecated
    public boolean confirmavel() { return informativo; }

    public PendenciaPublicacaoLojaDTO(String codigo, Categoria categoria, String titulo, String descricao,
            List<String> camposResponsaveis, String orientacao, Acao acao) {
        this(codigo, categoria, titulo, descricao, camposResponsaveis, orientacao, acao, false);
    }
}
