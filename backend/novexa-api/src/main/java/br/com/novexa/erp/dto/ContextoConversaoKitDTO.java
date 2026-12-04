package br.com.novexa.erp.dto;

import br.com.novexa.erp.service.ComposicaoProdutoService;
import java.math.BigDecimal;
import java.util.List;

public record ContextoConversaoKitDTO(
        boolean compostoAtual,
        BigDecimal saldoFisicoAtual,
        String unidadeMedida,
        boolean controlaEstoqueAtual,
        BigDecimal precoCustoAtual,
        boolean possuiVendasAnteriores,
        boolean possuiMovimentacoesAnteriores,
        boolean possuiEntradasRascunho,
        long quantidadeEntradasRascunho,
        boolean possuiVendasAbertas,
        long quantidadeVendasAbertas,
        boolean publicadoLojaVirtual,
        List<ComposicaoProdutoService.Dependente> kitsDependentes
) { }
