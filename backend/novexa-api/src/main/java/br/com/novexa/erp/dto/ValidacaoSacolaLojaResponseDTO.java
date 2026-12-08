package br.com.novexa.erp.dto;

import br.com.novexa.erp.service.DisponibilidadeLojaVirtualService;
import br.com.novexa.erp.service.ElegibilidadePublicacaoService;
import com.fasterxml.jackson.annotation.JsonInclude;

import java.math.BigDecimal;
import java.util.List;

public record ValidacaoSacolaLojaResponseDTO(boolean podeProsseguir, List<Item> itens) {
    public enum Motivo {
        PRODUTO_NAO_ENCONTRADO,
        PRODUTO_NAO_PUBLICADO,
        PRECO_ALTERADO,
        QUANTIDADE_INDISPONIVEL,
        PRODUTO_INATIVO,
        PRECO_INVALIDO,
        PRODUTO_COMPOSTO,
        PRODUTO_RESTRITO_NCM,
        PRODUTO_RESTRITO,
        ELEGIBILIDADE_INDETERMINADA
    }

    @JsonInclude(JsonInclude.Include.NON_NULL)
    public record Item(
            String productRef,
            Integer quantidadeSolicitada,
            BigDecimal precoAtual,
            boolean precoAlterado,
            DisponibilidadeLojaVirtualService.Estado disponibilidade,
            BigDecimal quantidadeMaxima,
            Boolean estoqueBaixo,
            ElegibilidadePublicacaoService.StatusOnline elegibilidadeOnline,
            String motivoElegibilidade,
            boolean valido,
            List<Motivo> divergencias) { }
}
