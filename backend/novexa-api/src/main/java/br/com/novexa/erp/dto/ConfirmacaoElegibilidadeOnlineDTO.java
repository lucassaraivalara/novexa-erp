package br.com.novexa.erp.dto;

import br.com.novexa.erp.service.ElegibilidadePublicacaoService;

public record ConfirmacaoElegibilidadeOnlineDTO(
        Long produtoId,
        boolean sucesso,
        boolean alterado,
        ElegibilidadePublicacaoService.StatusOnline elegibilidadeOnline,
        String motivoElegibilidade) { }
