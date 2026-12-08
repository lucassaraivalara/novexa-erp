package br.com.novexa.erp.service;

import br.com.novexa.erp.entity.ProdutoEntity;
import com.fasterxml.jackson.annotation.JsonInclude;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.Objects;

/** Leitura sem reservas ou movimentos; os consumidores fornecem o produto atual da loja. */
@Service
public class DisponibilidadeLojaVirtualService {
    public enum Estado { UNCONTROLLED, SOLD_OUT, AVAILABLE }

    @JsonInclude(JsonInclude.Include.NON_NULL)
    public record Resultado(ElegibilidadePublicacaoService.Resultado elegibilidade,
                            Estado disponibilidade, BigDecimal quantidadeMaxima, Boolean estoqueBaixo) { }

    private final ElegibilidadePublicacaoService elegibilidade;

    public DisponibilidadeLojaVirtualService(ElegibilidadePublicacaoService elegibilidade) {
        this.elegibilidade = elegibilidade;
    }

    public Resultado avaliar(ProdutoEntity produto) {
        return avaliar(produto, false);
    }

    public Resultado avaliar(ProdutoEntity produto, boolean publicacaoExplicitamenteAutorizada) {
        var resultado = elegibilidade.avaliar(produto, publicacaoExplicitamenteAutorizada);
        var empresa = Objects.requireNonNull(produto.getEmpresa(), "empresa do produto");
        boolean controleEfetivo = Boolean.TRUE.equals(empresa.getControlaEstoque())
                && Boolean.TRUE.equals(produto.getControlaEstoque());
        if (!controleEfetivo) return new Resultado(resultado, Estado.UNCONTROLLED, null, null);

        var saldo = Objects.requireNonNull(produto.getSaldoDisponivel(), "saldo disponível");
        var maximo = saldo.max(BigDecimal.ZERO).setScale(0, RoundingMode.FLOOR);
        boolean baixo = maximo.compareTo(BigDecimal.ONE) >= 0
                && maximo.compareTo(BigDecimal.valueOf(3)) <= 0;
        return new Resultado(resultado, maximo.signum() > 0 ? Estado.AVAILABLE : Estado.SOLD_OUT,
                maximo, baixo);
    }
}
