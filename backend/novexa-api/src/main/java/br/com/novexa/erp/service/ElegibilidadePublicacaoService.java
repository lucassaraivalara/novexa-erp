package br.com.novexa.erp.service;

import br.com.novexa.erp.dto.PendenciaPublicacaoLojaDTO;
import br.com.novexa.erp.entity.ClassificacaoOnline;
import br.com.novexa.erp.entity.ProdutoEntity;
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
        CLASSIFICACAO_PENDENTE,
        PRODUTO_RESTRITO
    }

    // Os termos são apenas triagem para revisão humana; não confirmam uma infração legal.
    private static final Pattern SINAL_DE_REVISAO = Pattern.compile(
            "\\b(tabaco|tabacos|kumbaya|rape|palheiro|palheiros|cigarro|cigarros|cigarrilha|charuto|charutos|gudang|paiol|blunt|blunts|cone\\s+g\\s*rollz|essencia\\s+narguile|essencia\\s+de\\s+narguile|carvao\\s+narguile|carvao\\s+de\\s+coco|rosh|narguile|bong|pipe|coletor\\s+de\\s+nectar|hash\\s+coletor|rosca\\s*510|bateria\\s*510|vape|pod\\s+descartavel|def|terpeno|chocogrower|hash\\s+balls|mta\\s+gummies|kit\\s+rick\\s+e\\s+morty|kit\\s+spliff)\\b");
    private static final Pattern SINAL_DE_CATEGORIA = Pattern.compile(
            "\\b(tabaco|tabacos|cigarro|cigarros|palheiro|palheiros|blunt|blunts|fumigeno|fumigenos|bong|pipe|narguile|vape|def|comestiveis\\s+terpenados)\\b");

    public record Resultado(Motivo motivo, List<PendenciaPublicacaoLojaDTO> pendencias) {
        public Resultado {
            pendencias = List.copyOf(pendencias);
        }

        public Resultado(Motivo motivo) {
            this(motivo, List.of());
        }

        public boolean elegivel() {
            return motivo == null;
        }

        public boolean exigeConfirmacao() {
            return pendencias.stream().anyMatch(PendenciaPublicacaoLojaDTO::confirmavel);
        }
    }

    public Resultado avaliar(ProdutoEntity produto) {
        Objects.requireNonNull(produto, "produto");
        List<PendenciaPublicacaoLojaDTO> pendencias = new ArrayList<>();
        Motivo motivo = null;
        if (!Boolean.TRUE.equals(produto.getAtivo())) {
            motivo = adicionarBloqueio(pendencias, Motivo.PRODUTO_INATIVO, PendenciaPublicacaoLojaDTO.Categoria.CADASTRO,
                    "Produto inativo", "A situação atual do cadastro está inativa.",
                    List.of("Situação: Inativo"), "Ative o produto na edição do cadastro.",
                    PendenciaPublicacaoLojaDTO.Acao.EDITAR_PRODUTO, motivo);
        }
        if (produto.getPrecoVenda() == null || produto.getPrecoVenda().compareTo(BigDecimal.ZERO) <= 0) {
            motivo = adicionarBloqueio(pendencias, Motivo.PRECO_INVALIDO, PendenciaPublicacaoLojaDTO.Categoria.COMERCIAL,
                    "Preço de venda inválido", "A publicação exige preço de venda maior que R$ 0,00.",
                    List.of("Preço de venda: ausente ou menor/igual a R$ 0,00"),
                    "Informe um preço de venda maior que zero.",
                    PendenciaPublicacaoLojaDTO.Acao.EDITAR_PRODUTO, motivo);
        }
        if (produto.isComposto()) {
            motivo = adicionarBloqueio(pendencias, Motivo.PRODUTO_COMPOSTO, PendenciaPublicacaoLojaDTO.Categoria.RESTRICAO,
                    "Produto composto (Kit/Combo)",
                    "A regra atual do ERP não permite publicar produtos compostos neste canal.",
                    List.of("Tipo do produto: composto"), "Cadastre um produto simples para publicá-lo nesta loja.",
                    PendenciaPublicacaoLojaDTO.Acao.NENHUMA, motivo);
        }

        ClassificacaoOnline classificacao = produto.getClassificacaoOnline() == null
                ? ClassificacaoOnline.AUTOMATICA : produto.getClassificacaoOnline();
        if (classificacao == ClassificacaoOnline.RESTRITO) {
            motivo = adicionarBloqueio(pendencias, Motivo.PRODUTO_RESTRITO, PendenciaPublicacaoLojaDTO.Categoria.RESTRICAO,
                    "Produto com restrição de exposição",
                    "Este produto está sujeito a uma restrição de exposição neste canal.",
                    List.of("Regra de exposição: produto restrito"),
                    "A edição do cadastro não remove esta restrição. Selecione outro produto autorizado para a loja.",
                    PendenciaPublicacaoLojaDTO.Acao.NENHUMA, motivo);
        } else if (classificacao == ClassificacaoOnline.AUTOMATICA && requerRevisaoDeClassificacao(produto)) {
            motivo = adicionarBloqueio(pendencias, Motivo.CLASSIFICACAO_PENDENTE, PendenciaPublicacaoLojaDTO.Categoria.RESTRICAO,
                    "Classificação precisa de revisão",
                    "O nome ou a categoria contém um sinal de revisão. Isso não confirma uma proibição; um ADMIN deve conferir o produto e registrar a classificação com justificativa.",
                    List.of("nome", "categoria", "classificação regulatória"),
                    "Revise a classificação antes de publicar; o texto do nome, sozinho, não decide a permissão.",
                    PendenciaPublicacaoLojaDTO.Acao.REVISAR_CLASSIFICACAO, motivo);
        }

        if (produto.getDescricao() == null || produto.getDescricao().isBlank()) {
            pendencias.add(avisar("DESCRICAO_AUSENTE", PendenciaPublicacaoLojaDTO.Categoria.CADASTRO,
                    "Descrição não informada", "O produto será publicado sem descrição adicional.", List.of("descrição"),
                    "Você pode incluir uma descrição no cadastro.", PendenciaPublicacaoLojaDTO.Acao.EDITAR_PRODUTO));
        }
        if (produto.getImagemPath() == null || produto.getImagemPath().isBlank()) {
            pendencias.add(avisar("IMAGEM_AUSENTE", PendenciaPublicacaoLojaDTO.Categoria.CADASTRO,
                    "Sem fotografia", "A vitrine usará o fallback visual padrão.", List.of("imagem"),
                    "Você pode adicionar uma imagem no cadastro.", PendenciaPublicacaoLojaDTO.Acao.EDITAR_PRODUTO));
        }
        if (produto.getCategoria() == null) {
            pendencias.add(avisar("CATEGORIA_AUSENTE", PendenciaPublicacaoLojaDTO.Categoria.CADASTRO,
                    "Sem categoria", "O produto poderá aparecer na categoria geral da loja.", List.of("categoria"),
                    "Você pode selecionar uma categoria no cadastro.", PendenciaPublicacaoLojaDTO.Acao.EDITAR_PRODUTO));
        }
        boolean controlaEstoque = produto.getEmpresa() != null
                && Boolean.TRUE.equals(produto.getEmpresa().getControlaEstoque())
                && Boolean.TRUE.equals(produto.getControlaEstoque());
        BigDecimal estoqueAtual = produto.getEstoqueAtual();
        if (!produto.isComposto() && controlaEstoque && estoqueAtual != null
                && estoqueAtual.max(BigDecimal.ZERO).setScale(0, java.math.RoundingMode.FLOOR).signum() == 0) {
            pendencias.add(avisar("ESTOQUE_ZERADO", PendenciaPublicacaoLojaDTO.Categoria.COMERCIAL,
                    "Estoque zerado", "O produto continuará visível como esgotado; a validação da sacola impedirá a compra enquanto não houver saldo.",
                    List.of("estoque"), "Reponha o estoque se quiser voltar a aceitar pedidos.", PendenciaPublicacaoLojaDTO.Acao.NENHUMA));
        }

        return new Resultado(motivo, pendencias);
    }

    public List<Motivo> avaliarTodos(ProdutoEntity produto) {
        return avaliar(produto).pendencias().stream()
                .filter(pendencia -> !pendencia.confirmavel())
                .map(pendencia -> Motivo.valueOf(pendencia.codigo()))
                .toList();
    }

    public List<PendenciaPublicacaoLojaDTO> descreverPendencias(ProdutoEntity produto) {
        return avaliar(produto).pendencias();
    }

    private boolean requerRevisaoDeClassificacao(ProdutoEntity produto) {
        String nome = normalizar(produto.getNome());
        String categoria = normalizar(produto.getCategoria() == null ? null : produto.getCategoria().getNome());
        return SINAL_DE_REVISAO.matcher(nome).find() || SINAL_DE_CATEGORIA.matcher(categoria).find();
    }

    private Motivo adicionarBloqueio(List<PendenciaPublicacaoLojaDTO> pendencias, Motivo codigo,
            PendenciaPublicacaoLojaDTO.Categoria categoria, String titulo, String descricao,
            List<String> campos, String orientacao, PendenciaPublicacaoLojaDTO.Acao acao, Motivo motivoAtual) {
        pendencias.add(new PendenciaPublicacaoLojaDTO(codigo.name(), categoria, titulo, descricao,
                campos, orientacao, acao, false));
        return motivoAtual == null ? codigo : motivoAtual;
    }

    private PendenciaPublicacaoLojaDTO avisar(String codigo, PendenciaPublicacaoLojaDTO.Categoria categoria,
            String titulo, String descricao, List<String> campos, String orientacao,
            PendenciaPublicacaoLojaDTO.Acao acao) {
        return new PendenciaPublicacaoLojaDTO(codigo, categoria, titulo, descricao, campos, orientacao, acao, true);
    }

    private String normalizar(String valor) {
        String semAcentos = Normalizer.normalize(Objects.toString(valor, ""), Normalizer.Form.NFD)
                .replaceAll("\\p{M}+", "");
        return semAcentos.toLowerCase(Locale.ROOT).replaceAll("[^a-z0-9]+", " ").trim();
    }
}
