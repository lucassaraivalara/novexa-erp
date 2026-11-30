package br.com.novexa.erp.service;

import br.com.novexa.erp.entity.ProdutoEntity;
import br.com.novexa.erp.dto.PendenciaPublicacaoLojaDTO;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;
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
        var motivos = avaliarTodos(produto);
        return new Resultado(motivos.isEmpty() ? null : motivos.get(0));
    }

    public List<Motivo> avaliarTodos(ProdutoEntity produto) {
        Objects.requireNonNull(produto, "produto");
        var motivos = new ArrayList<Motivo>();
        if (!Boolean.TRUE.equals(produto.getAtivo())) {
            motivos.add(Motivo.PRODUTO_INATIVO);
        }
        if (produto.getPrecoVenda() == null || produto.getPrecoVenda().compareTo(BigDecimal.ZERO) <= 0) {
            motivos.add(Motivo.PRECO_INVALIDO);
        }
        if (produto.isComposto()) {
            motivos.add(Motivo.PRODUTO_COMPOSTO);
        }
        return List.copyOf(motivos);
    }

    public List<PendenciaPublicacaoLojaDTO> descreverPendencias(ProdutoEntity produto) {
        return avaliarTodos(produto).stream().map(this::descrever).toList();
    }

    private PendenciaPublicacaoLojaDTO descrever(Motivo motivo) {
        return switch (motivo) {
            case PRODUTO_INATIVO -> new PendenciaPublicacaoLojaDTO(
                    motivo.name(), PendenciaPublicacaoLojaDTO.Categoria.CADASTRO,
                    "Produto inativo", "A situação atual do cadastro está inativa.",
                    List.of("Situação: Inativo"), "Ative o produto na edição do cadastro.",
                    PendenciaPublicacaoLojaDTO.Acao.EDITAR_PRODUTO);
            case PRECO_INVALIDO -> new PendenciaPublicacaoLojaDTO(
                    motivo.name(), PendenciaPublicacaoLojaDTO.Categoria.COMERCIAL,
                    "Preço de venda inválido", "A publicação exige preço de venda maior que R$ 0,00.",
                    List.of("Preço de venda: ausente ou menor/igual a R$ 0,00"),
                    "Informe um preço de venda maior que zero.",
                    PendenciaPublicacaoLojaDTO.Acao.EDITAR_PRODUTO);
            case PRODUTO_COMPOSTO -> new PendenciaPublicacaoLojaDTO(
                    motivo.name(), PendenciaPublicacaoLojaDTO.Categoria.RESTRICAO,
                    "Produto composto (Kit/Combo)",
                    "A regra atual do ERP não permite publicar produtos compostos neste canal.",
                    List.of("Tipo do produto: composto"),
                    "Cadastre um produto simples para publicá-lo nesta loja.",
                    PendenciaPublicacaoLojaDTO.Acao.NENHUMA);
        };
    }
}
