package br.com.novexa.erp.service;

import br.com.novexa.erp.dto.PendenciaPublicacaoLojaDTO;
import br.com.novexa.erp.entity.ProdutoEntity;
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
        PRODUTO_COMPOSTO,
        PRODUTO_RESTRITO_NCM,
        PRODUTO_RESTRITO,
        ELEGIBILIDADE_INDETERMINADA
    }

    public enum StatusOnline { APPROVED, RESTRICTED, INDETERMINATE }

    public record Resultado(Motivo motivo, StatusOnline elegibilidadeOnline,
                            String motivoElegibilidade, List<PendenciaPublicacaoLojaDTO> pendencias) {
        public Resultado {
            Objects.requireNonNull(elegibilidadeOnline, "elegibilidadeOnline");
            pendencias = List.copyOf(pendencias);
        }

        public Resultado(Motivo motivo, List<PendenciaPublicacaoLojaDTO> pendencias) {
            this(motivo, motivo == null ? StatusOnline.APPROVED : StatusOnline.RESTRICTED,
                    motivo == null ? "DECISAO_EXPLICITA" : motivo.name(), pendencias);
        }

        public Resultado(Motivo motivo) {
            this(motivo, List.of());
        }

        public boolean elegivel() {
            return motivo == null && elegibilidadeOnline == StatusOnline.APPROVED;
        }

    }

    public Resultado avaliar(ProdutoEntity produto) {
        Objects.requireNonNull(produto, "produto");
        List<PendenciaPublicacaoLojaDTO> pendencias = new ArrayList<>();
        Motivo motivo = null;
        StatusOnline status = StatusOnline.APPROVED;
        String motivoStatus = "SEM_RESTRICAO_ESPECIFICA";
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

        if (semImagem(produto)) {
            pendencias.add(avisar("IMAGEM_AUSENTE", PendenciaPublicacaoLojaDTO.Categoria.CADASTRO,
                    "Sem imagem", "O produto será exibido com a imagem padrão da loja.", List.of(),
                    "", PendenciaPublicacaoLojaDTO.Acao.EDITAR_PRODUTO));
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

        return new Resultado(motivo, status, motivoStatus, pendencias);
    }

    /**
     * Compatibilidade com consumidores internos: publicação controla o vínculo,
     * não altera a elegibilidade nem certifica conformidade regulatória.
     */
    public Resultado avaliar(ProdutoEntity produto, boolean publicacaoExplicitamenteAutorizada) {
        return avaliar(produto);
    }

    static boolean semImagem(ProdutoEntity produto) {
        return produto.getImagemPath() == null || produto.getImagemPath().isBlank();
    }

    public List<Motivo> avaliarTodos(ProdutoEntity produto) {
        return avaliar(produto).pendencias().stream()
                .filter(pendencia -> !pendencia.informativo())
                .map(pendencia -> Motivo.valueOf(pendencia.codigo()))
                .toList();
    }

    public List<PendenciaPublicacaoLojaDTO> descreverPendencias(ProdutoEntity produto) {
        return avaliar(produto).pendencias();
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

}
