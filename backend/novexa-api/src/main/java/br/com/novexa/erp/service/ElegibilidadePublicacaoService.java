package br.com.novexa.erp.service;

import br.com.novexa.erp.entity.ProdutoEntity;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.text.Normalizer;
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
        if (produtoRestrito(produto)) {
            return new Resultado(Motivo.PRODUTO_RESTRITO);
        }

        return new Resultado(null);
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
