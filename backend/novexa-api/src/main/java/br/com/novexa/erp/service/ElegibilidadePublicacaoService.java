package br.com.novexa.erp.service;

import br.com.novexa.erp.entity.ProdutoEntity;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.util.Objects;

@Service
public class ElegibilidadePublicacaoService {

    public enum Motivo {
        PRODUTO_INATIVO,
        PRECO_INVALIDO,
        PRODUTO_COMPOSTO
    }

    public record Resultado(Motivo motivo) {
        public boolean elegivel() {
            return motivo == null;
        }
    }

    public Resultado avaliar(ProdutoEntity produto) {
        Objects.requireNonNull(produto, "produto");

        if (!Boolean.TRUE.equals(produto.getAtivo())) {
            return new Resultado(Motivo.PRODUTO_INATIVO);
        }
        if (produto.getPrecoVenda() == null || produto.getPrecoVenda().compareTo(BigDecimal.ZERO) <= 0) {
            return new Resultado(Motivo.PRECO_INVALIDO);
        }
        if (produto.isComposto()) {
            return new Resultado(Motivo.PRODUTO_COMPOSTO);
        }

        return new Resultado(null);
    }
}
