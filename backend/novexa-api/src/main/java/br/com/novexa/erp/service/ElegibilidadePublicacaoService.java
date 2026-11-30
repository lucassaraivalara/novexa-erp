package br.com.novexa.erp.service;

import br.com.novexa.erp.entity.ProdutoEntity;
import br.com.novexa.erp.dto.PendenciaPublicacaoLojaDTO;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.text.Normalizer;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Objects;
import java.util.regex.Pattern;

@Service
public class ElegibilidadePublicacaoService {

    public enum Motivo {
        PRODUTO_INATIVO,
        PRECO_INVALIDO,
        PRODUTO_COMPOSTO,
        PRODUTO_RESTRITO
    }

    // Mantém no servidor a classificação regulatória e as exceções de acessórios do Site-Loja.
    private static final Pattern RESTRICTED_NAME = Pattern.compile(
            "\\b(tabaco|tabacos|kumbaya|rape|palheiro|palheiros|cigarro|cigarros|cigarrilha|charuto|charutos|gudang|paiol|blunt|blunts|cone\\s+g\\s*rollz|essencia\\s+narguile|essencia\\s+de\\s+narguile|carvao\\s+narguile|carvao\\s+de\\s+coco|rosh|narguile|bong|pipe|coletor\\s+de\\s+nectar|hash\\s+coletor|rosca\\s*510|bateria\\s*510|vape|pod\\s+descartavel|def|terpeno|chocogrower|hash\\s+balls|mta\\s+gummies|kit\\s+rick\\s+e\\s+morty|kit\\s+spliff)\\b");
    private static final Pattern RESTRICTED_CATEGORY = Pattern.compile(
            "\\b(tabaco|tabacos|cigarro|cigarros|palheiro|palheiros|blunt|blunts|fumigeno|fumigenos|bong|pipe|narguile|vape|def|comestiveis\\s+terpenados)\\b");
    private static final Pattern SAFE_ACCESSORY = Pattern.compile(
            "\\b(porta\\s+(fumo|tabaco|cigarro|beck|seda)|case|handbag|shoulder\\s*bag|pote\\s+hermetico|cinzeiro|bandeja|dichavador|cuia|piteira|seda|celulose|filtro|bolador|tesoura|isqueiro|macarico|fluido|gas\\s+butano|balanca|limpador)\\b");
    private static final Pattern RESTRICTED_NAME_EXCEPTION = Pattern.compile(
            "\\b(porta\\s+(fumo|tabaco|cigarro)|limpador)\\b");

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
        if (produtoRestrito(produto)) {
            motivos.add(Motivo.PRODUTO_RESTRITO);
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
            case PRODUTO_RESTRITO -> new PendenciaPublicacaoLojaDTO(
                    motivo.name(), PendenciaPublicacaoLojaDTO.Categoria.RESTRICAO,
                    "Produto com restrição de exposição",
                    "Este produto está sujeito a uma restrição de exposição neste canal.",
                    List.of("Regra de exposição: produto restrito"),
                    "A edição do cadastro não remove esta restrição. Selecione outro produto autorizado para a loja.",
                    PendenciaPublicacaoLojaDTO.Acao.NENHUMA);
        };
    }

    private boolean produtoRestrito(ProdutoEntity produto) {
        String nome = normalizar(produto.getNome());
        String categoria = normalizar(produto.getCategoria() == null ? null : produto.getCategoria().getNome());
        if (nome.isBlank()) return false;

        if (RESTRICTED_NAME.matcher(nome).find()) {
            return !RESTRICTED_NAME_EXCEPTION.matcher(nome).find();
        }
        return RESTRICTED_CATEGORY.matcher(categoria).find()
                && !SAFE_ACCESSORY.matcher(nome).find();
    }

    private String normalizar(String valor) {
        String semAcentos = Normalizer.normalize(Objects.toString(valor, ""), Normalizer.Form.NFD)
                .replaceAll("\\p{M}+", "");
        return semAcentos.toLowerCase(Locale.ROOT).replaceAll("[^a-z0-9]+", " ").trim();
    }
}
