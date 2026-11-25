package br.com.novexa.erp.service;

import br.com.novexa.erp.entity.MeioReembolsoDevolucao;
import java.math.BigDecimal;
import java.math.BigInteger;
import java.math.RoundingMode;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/** Cálculos sobre snapshots históricos; não consulta cadastros atuais. */
public final class CalculoDevolucao {
    public record Item(long id, int ordem, BigDecimal subtotal) { }
    public record LinhaSolicitada(br.com.novexa.erp.entity.ItemVendaEntity item,
                                  BigDecimal quantidade, BigDecimal quantidadeAnterior,
                                  br.com.novexa.erp.entity.CondicaoItemDevolucao condicao) { }
    public record Destinos(BigDecimal abatimento, BigDecimal reembolso,
                           MeioReembolsoDevolucao meioReembolso, BigDecimal credito,
                           BigDecimal restauracao) { }
    private record Parcela(Item item, BigInteger centavos, BigInteger resto) { }

    public static Map<Long, BigDecimal> ratear(List<Item> itens, BigDecimal desconto) {
        if (itens.isEmpty() || desconto.signum() < 0) throw new IllegalArgumentException("Desconto inválido.");
        BigInteger descontoCentavos = centavos(desconto);
        BigInteger total = itens.stream().map(i -> centavos(i.subtotal())).reduce(BigInteger.ZERO, BigInteger::add);
        if (total.signum() <= 0 || descontoCentavos.compareTo(total) > 0
                || itens.stream().anyMatch(i -> i.subtotal().signum() < 0)
                || itens.stream().map(Item::id).distinct().count() != itens.size())
            throw new IllegalArgumentException("Histórico de valores inconsistente.");
        List<Parcela> parcelas = itens.stream().map(i -> {
            BigInteger[] div = descontoCentavos.multiply(centavos(i.subtotal())).divideAndRemainder(total);
            return new Parcela(i, div[0], div[1]);
        }).sorted(Comparator.comparing(Parcela::resto).reversed()
                .thenComparingInt(p -> p.item().ordem()).thenComparingLong(p -> p.item().id())).toList();
        int restantes = descontoCentavos.subtract(parcelas.stream().map(Parcela::centavos)
                .reduce(BigInteger.ZERO, BigInteger::add)).intValueExact();
        Map<Long, BigDecimal> resultado = new HashMap<>();
        for (int i = 0; i < parcelas.size(); i++) {
            Parcela p = parcelas.get(i);
            BigInteger descontoItem = p.centavos().add(i < restantes ? BigInteger.ONE : BigInteger.ZERO);
            resultado.put(p.item().id(), new BigDecimal(centavos(p.item().subtotal()).subtract(descontoItem), 2));
        }
        return resultado;
    }

    public static BigDecimal valorParcial(BigDecimal liquido, BigDecimal quantidadeOriginal,
                                    BigDecimal quantidadeAnterior, BigDecimal quantidadeNova) {
        centavos(liquido);
        if (liquido.signum() < 0 || quantidadeOriginal.signum() <= 0 || quantidadeAnterior.signum() < 0
                || quantidadeNova.signum() <= 0 || quantidadeAnterior.add(quantidadeNova).compareTo(quantidadeOriginal) > 0)
            throw new IllegalArgumentException("Quantidade ou valor inválido.");
        BigDecimal depois = liquido.multiply(quantidadeAnterior.add(quantidadeNova))
                .divide(quantidadeOriginal, 2, RoundingMode.HALF_UP);
        BigDecimal antes = liquido.multiply(quantidadeAnterior).divide(quantidadeOriginal, 2, RoundingMode.HALF_UP);
        return depois.subtract(antes);
    }

    /** Valor reconhecido da operação a partir das linhas solicitadas (snapshots da venda faturada). */
    public static BigDecimal valorReconhecido(br.com.novexa.erp.entity.VendaEntity venda,
            List<LinhaSolicitada> linhas) {
        var liquidos = ratear(venda.getItens().stream()
                .map(i -> new Item(i.getId(), i.getOrdem(), i.getSubtotal())).toList(), venda.getDesconto());
        var total = BigDecimal.ZERO.setScale(2);
        for (LinhaSolicitada linha : linhas) {
            total = total.add(valorParcial(liquidos.get(linha.item().getId()), linha.item().getQuantidade(),
                    linha.quantidadeAnterior(), linha.quantidade()));
        }
        return total;
    }

    /** Prepara o agregado persistível usando exclusivamente os snapshots da venda faturada. */
    public static br.com.novexa.erp.entity.DevolucaoVendaEntity preparar(
            br.com.novexa.erp.entity.EmpresaEntity empresa,
            br.com.novexa.erp.entity.VendaEntity venda,
            br.com.novexa.erp.entity.UsuarioEntity operador,
            br.com.novexa.erp.entity.SessaoCaixaEntity sessao,
            java.util.UUID chave, String resumo, String motivo, List<LinhaSolicitada> linhas, Destinos destinos) {
        if (linhas.isEmpty() || venda.getEmpresa().getId() == null
                || !venda.getEmpresa().getId().equals(empresa.getId()))
            throw new IllegalArgumentException("Venda ou itens incompatíveis com a empresa.");
        java.util.Set<Long> itensVenda = venda.getItens().stream().map(i -> i.getId())
                .collect(java.util.stream.Collectors.toSet());
        var liquidos = ratear(venda.getItens().stream()
                .map(i -> new Item(i.getId(), i.getOrdem(), i.getSubtotal())).toList(), venda.getDesconto());
        var valores = new java.util.ArrayList<java.util.Map.Entry<LinhaSolicitada, BigDecimal>>();
        var reconhecido = BigDecimal.ZERO.setScale(2);
        for (LinhaSolicitada linha : linhas) {
            var item = linha.item();
            if (item.getId() == null || !itensVenda.contains(item.getId()) || !item.getVenda().getId().equals(venda.getId()))
                throw new IllegalArgumentException("Item não pertence à venda original.");
            var valor = valorParcial(liquidos.get(item.getId()), item.getQuantidade(),
                    linha.quantidadeAnterior(), linha.quantidade());
            valores.add(java.util.Map.entry(linha, valor));
            reconhecido = reconhecido.add(valor);
        }
        validarDestinos(venda, destinos, reconhecido);
        var devolucao = new br.com.novexa.erp.entity.DevolucaoVendaEntity(empresa, venda, operador, sessao,
                chave, resumo, motivo, destinos.reembolso(), destinos.abatimento(), destinos.credito(),
                destinos.restauracao());
        for (var valor : valores) {
            var linha = valor.getKey();
            devolucao.adicionar(new br.com.novexa.erp.entity.ItemDevolucaoVendaEntity(
                    devolucao, linha.item(), linha.condicao(), linha.quantidade(), valor.getValue()));
        }
        return devolucao;
    }

    /** Abatimento + restauração + reembolso + crédito fecham o valor reconhecido, sem exceder o elegível líquido. */
    public static void validarDestinos(br.com.novexa.erp.entity.VendaEntity venda, Destinos d, BigDecimal reconhecido) {
        var abatimento = d.abatimento() == null ? BigDecimal.ZERO.setScale(2) : d.abatimento();
        var reembolso = d.reembolso() == null ? BigDecimal.ZERO.setScale(2) : d.reembolso();
        var credito = d.credito() == null ? BigDecimal.ZERO.setScale(2) : d.credito();
        var restauracao = d.restauracao() == null ? BigDecimal.ZERO.setScale(2) : d.restauracao();
        if (abatimento.signum() < 0 || reembolso.signum() < 0 || credito.signum() < 0 || restauracao.signum() < 0
                || abatimento.stripTrailingZeros().scale() > 2 || reembolso.stripTrailingZeros().scale() > 2
                || credito.stripTrailingZeros().scale() > 2 || restauracao.stripTrailingZeros().scale() > 2)
            throw new IllegalArgumentException("Destinos financeiros inválidos.");
        if (abatimento.add(restauracao).add(reembolso).add(credito).compareTo(reconhecido) != 0)
            throw new IllegalArgumentException("Abatimento, restauração e destinos devem fechar o valor reconhecido da devolução.");
        if (restauracao.signum() > 0 && venda.getCliente() == null)
            throw new IllegalArgumentException("Restauração de crédito exige cliente identificado na venda original.");
        if (reembolso.signum() > 0 && d.meioReembolso() == null)
            throw new IllegalArgumentException("Meio de reembolso obrigatório quando há reembolso.");
        if (credito.signum() > 0 && venda.getCliente() == null)
            throw new IllegalArgumentException("Crédito exige cliente identificado na venda original.");
    }

    private static BigInteger centavos(BigDecimal valor) {
        return valor.movePointRight(2).toBigIntegerExact();
    }
}
