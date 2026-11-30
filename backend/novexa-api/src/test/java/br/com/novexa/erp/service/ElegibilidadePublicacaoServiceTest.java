package br.com.novexa.erp.service;

import br.com.novexa.erp.entity.ProdutoEntity;
import br.com.novexa.erp.entity.CategoriaProdutoEntity;
import br.com.novexa.erp.entity.EmpresaEntity;
import br.com.novexa.erp.entity.ClassificacaoOnline;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

class ElegibilidadePublicacaoServiceTest {

    private final ElegibilidadePublicacaoService elegibilidade = new ElegibilidadePublicacaoService();

    @Test
    void recusaProdutoInativo() {
        var produto = produto("UN");
        produto.setAtivo(false);

        assertThat(elegibilidade.avaliar(produto).motivo())
                .isEqualTo(ElegibilidadePublicacaoService.Motivo.PRODUTO_INATIVO);
    }

    @Test
    void recusaPrecoAusenteOuNaoPositivo() {
        for (var preco : new BigDecimal[]{null, BigDecimal.ZERO, new BigDecimal("-0.01")}) {
            var produto = produto("UN");
            produto.setPrecoVenda(preco);

            assertThat(elegibilidade.avaliar(produto).motivo())
                    .isEqualTo(ElegibilidadePublicacaoService.Motivo.PRECO_INVALIDO);
        }
    }

    @Test
    void recusaKitOuProdutoComposto() {
        for (var unidade : List.of("UN", "KG", "MEDIDA-LEGADA")) {
            var produto = produto(unidade);
            produto.setComposto(true);
            assertThat(elegibilidade.avaliar(produto).motivo())
                    .isEqualTo(ElegibilidadePublicacaoService.Motivo.PRODUTO_COMPOSTO);
        }
    }

    @Test
    void unidadeOuClassificacaoAnteriorNaoImpedemPublicacao() {
        for (var unidade : List.of("UN", "KG", "L", "MEDIDA-LEGADA")) {
            var produto = produto(unidade);
            produto.setEstoqueAtual(new BigDecimal("12.750"));

            var resultado = elegibilidade.avaliar(produto);

            assertThat(resultado.elegivel()).isTrue();
            assertThat(resultado.motivo()).isNull();
            assertThat(produto.getEstoqueAtual()).isEqualByComparingTo("12.750");
        }
    }

    @Test
    void aceitaInteiraSemInferirPelaUnidadeSaldoOuControleDeEstoque() {
        for (var unidade : List.of("UN", "KG", "L")) {
            for (var saldo : List.of("12.750", "1.000", "0.000", "-1.250")) {
                for (var controlaEstoque : List.of(true, false)) {
                    var produto = produto(unidade);
                    produto.setEstoqueAtual(new BigDecimal(saldo));
                    produto.setControlaEstoque(controlaEstoque);

                    var resultado = elegibilidade.avaliar(produto);

                    assertThat(resultado.elegivel()).isTrue();
                    assertThat(resultado.motivo()).isNull();
                    assertThat(produto.getEstoqueAtual()).isEqualByComparingTo(saldo);
                    assertThat(produto.getControlaEstoque()).isEqualTo(controlaEstoque);
                }
            }
        }
    }

    @Test
    void sinaisAutomaticosPedemRevisaoSemDeclararRestricaoLegal() {
        var empresa = new EmpresaEntity();
        var categoriaFumigenos = new CategoriaProdutoEntity(empresa, "Fumígenos", true);

        var tabaco = produto("UN");
        tabaco.setNome("Tabaco Hakkah 20g");
        tabaco.setCategoria(categoriaFumigenos);
        var sinal = elegibilidade.avaliar(tabaco);
        assertThat(sinal.motivo()).isEqualTo(ElegibilidadePublicacaoService.Motivo.CLASSIFICACAO_PENDENTE);
        assertThat(sinal.pendencias()).anySatisfy(p -> {
            assertThat(p.codigo()).isEqualTo("CLASSIFICACAO_PENDENTE");
            assertThat(p.confirmavel()).isFalse();
            assertThat(p.acao()).isEqualTo(br.com.novexa.erp.dto.PendenciaPublicacaoLojaDTO.Acao.REVISAR_CLASSIFICACAO);
        });

        var acessorio = produto("UN");
        acessorio.setNome("Piteira de metal");
        acessorio.setCategoria(categoriaFumigenos);
        acessorio.setClassificacaoOnline(ClassificacaoOnline.PERMITIDO);
        assertThat(elegibilidade.avaliar(acessorio).elegivel()).isTrue();

        var portaTabaco = produto("UN");
        portaTabaco.setNome("Porta tabaco");
        assertThat(elegibilidade.avaliar(portaTabaco).motivo())
                .isEqualTo(ElegibilidadePublicacaoService.Motivo.CLASSIFICACAO_PENDENTE);
    }

    @Test
    void restricaoConfirmadaBloqueiaMesmoComAvisosCadastrais() {
        var produto = produto("UN");
        produto.setClassificacaoOnline(ClassificacaoOnline.RESTRITO);

        var resultado = elegibilidade.avaliar(produto);

        assertThat(resultado.motivo()).isEqualTo(ElegibilidadePublicacaoService.Motivo.PRODUTO_RESTRITO);
        assertThat(resultado.exigeConfirmacao()).isTrue();
        assertThat(resultado.pendencias()).anySatisfy(p -> {
            assertThat(p.codigo()).isEqualTo("PRODUTO_RESTRITO");
            assertThat(p.confirmavel()).isFalse();
        });
    }

    @Test
    void cadastroIncompletoEEstoqueZeradoSaoAvisosConfirmaveis() {
        var empresa = new EmpresaEntity();
        empresa.setControlaEstoque(true);
        var produto = produto("UN");
        produto.setEmpresa(empresa);
        produto.setEstoqueAtual(BigDecimal.ZERO);

        var resultado = elegibilidade.avaliar(produto);

        assertThat(resultado.elegivel()).isTrue();
        assertThat(resultado.exigeConfirmacao()).isTrue();
        assertThat(resultado.pendencias()).extracting(p -> p.codigo())
                .contains("DESCRICAO_AUSENTE", "IMAGEM_AUSENTE", "CATEGORIA_AUSENTE", "ESTOQUE_ZERADO");
        assertThat(resultado.pendencias()).allSatisfy(p -> assertThat(p.confirmavel()).isTrue());
    }

    @Test
    void estoqueNaoControladoNaoGeraAvisoDeEstoque() {
        var empresa = new EmpresaEntity();
        empresa.setControlaEstoque(true);
        var produto = produto("UN");
        produto.setEmpresa(empresa);
        produto.setControlaEstoque(false);
        produto.setEstoqueAtual(BigDecimal.ZERO);

        assertThat(elegibilidade.avaliar(produto).pendencias())
                .noneMatch(p -> p.codigo().equals("ESTOQUE_ZERADO"));
    }

    @Test
    private ProdutoEntity produto(String unidade) {
        var produto = new ProdutoEntity();
        produto.setNome("Produto de teste");
        produto.setUnidadeMedida(unidade);
        produto.setPrecoVenda(new BigDecimal("10.00"));
        produto.setAtivo(true);
        return produto;
    }
}
