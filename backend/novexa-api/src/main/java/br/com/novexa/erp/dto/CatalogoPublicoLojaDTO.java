package br.com.novexa.erp.dto;

import br.com.novexa.erp.service.DisponibilidadeLojaVirtualService;
import br.com.novexa.erp.service.ElegibilidadePublicacaoService;
import com.fasterxml.jackson.annotation.JsonInclude;

import java.math.BigDecimal;
import java.util.List;

public record CatalogoPublicoLojaDTO(List<Produto> produtos) {
    @JsonInclude(JsonInclude.Include.NON_NULL)
    public record Produto(
            String productRef,
            String nome,
            String unidadeMedida,
            String categoria,
            String marca,
            BigDecimal preco,
            String imagemUrl,
            DisponibilidadeLojaVirtualService.Estado disponibilidade,
            BigDecimal quantidadeMaxima,
            Boolean estoqueBaixo,
            ElegibilidadePublicacaoService.StatusOnline elegibilidadeOnline,
            String motivoElegibilidade) { }
}
