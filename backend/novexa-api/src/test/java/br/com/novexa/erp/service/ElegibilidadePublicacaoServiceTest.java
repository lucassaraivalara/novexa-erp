package br.com.novexa.erp.service;

import br.com.novexa.erp.dto.PendenciaPublicacaoLojaDTO;
import br.com.novexa.erp.entity.CategoriaProdutoEntity;
import br.com.novexa.erp.entity.ClassificacaoOnline;
import br.com.novexa.erp.entity.EmpresaEntity;
import br.com.novexa.erp.entity.ProdutoEntity;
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
    void informaTodasAsPendenciasSemAlterarOMotivoPrincipalHistorico() {
        var produto = produto("UN");
        produto.setAtivo(false);
        produto.setPrecoVenda(BigDecimal.ZERO);
        produto.setComposto(true);

        assertThat(elegibilidade.avaliarTodos(produto)).containsExactly(
                ElegibilidadePublicacaoService.Motivo.PRODUTO_INATIVO,
                ElegibilidadePublicacaoService.Motivo.PRECO_INVALIDO,
                ElegibilidadePublicacaoService.Motivo.PRODUTO_COMPOSTO);
        assertThat(elegibilidade.avaliar(produto).motivo())
                .isEqualTo(ElegibilidadePublicacaoService.Motivo.PRODUTO_INATIVO);
        assertThat(elegibilidade.descreverPendencias(produto))
                .extracting("codigo")
                .containsExactly("PRODUTO_INATIVO", "PRECO_INVALIDO", "PRODUTO_COMPOSTO",
                        "IMAGEM_AUSENTE", "CATEGORIA_AUSENTE");
        assertThat(elegibilidade.descreverPendencias(produto).get(1).camposResponsaveis())
                .containsExactly("Preço de venda: ausente ou menor/igual a R$ 0,00");
    }

    @Test
    void palavrasNoNomeOuCategoriaNaoCriamBloqueioOuRevisao() {
        var empresa = new EmpresaEntity();
        var categoriaFumigenos = new CategoriaProdutoEntity(empresa, "Fumígenos", true);

        var tabaco = produto("UN");
        tabaco.setClassificacaoOnline(ClassificacaoOnline.PERMITIDO);
        tabaco.setNome("Vape Piteira de metal");
        tabaco.setCategoria(categoriaFumigenos);
        var sinal = elegibilidade.avaliar(tabaco);
        assertThat(sinal.elegivel()).isTrue();
        assertThat(sinal.motivo()).isNull();
        assertThat(sinal.pendencias()).noneMatch(p -> p.codigo().contains("CLASSIFICACAO"));
        assertThat(elegibilidade.avaliarTodos(tabaco)).isEmpty();

        var todasPendencias = produto("UN");
        todasPendencias.setClassificacaoOnline(ClassificacaoOnline.PERMITIDO);
        todasPendencias.setAtivo(false);
        todasPendencias.setNome("Vape Piteira de metal");
        todasPendencias.setCategoria(categoriaFumigenos);
        assertThat(elegibilidade.avaliarTodos(todasPendencias)).containsExactly(
                ElegibilidadePublicacaoService.Motivo.PRODUTO_INATIVO);
        assertThat(elegibilidade.avaliar(todasPendencias).motivo())
                .isEqualTo(ElegibilidadePublicacaoService.Motivo.PRODUTO_INATIVO);

        var acessorio = produto("UN");
        acessorio.setClassificacaoOnline(ClassificacaoOnline.PERMITIDO);
        acessorio.setNome("Vape Piteira de metal");
        acessorio.setCategoria(categoriaFumigenos);
        assertThat(elegibilidade.avaliar(acessorio).elegivel()).isTrue();
    }

    @Test
    void bloqueiaSomenteNcmsDeProdutosFumigenosEdispositivosDef() {
        for (var ncm : List.of("24021000", "24022000", "24029000", "24031100", "24031900",
                "24041100", "24041200", "24041900", "85434000")) {
            var produto = produto("UN");
            produto.setNcm(ncm);

            var resultado = elegibilidade.avaliar(produto);

            assertThat(resultado.elegivel()).as("NCM %s", ncm).isFalse();
            assertThat(resultado.motivo()).as("NCM %s", ncm)
                    .isEqualTo(ElegibilidadePublicacaoService.Motivo.PRODUTO_RESTRITO_NCM);
            assertThat(resultado.pendencias()).anySatisfy(p -> {
                assertThat(p.codigo()).isEqualTo("PRODUTO_RESTRITO_NCM");
                assertThat(p.informativo()).isFalse();
                assertThat(p.camposResponsaveis()).contains("NCM: " + ncm);
                assertThat(p.acao()).isEqualTo(PendenciaPublicacaoLojaDTO.Acao.EDITAR_PRODUTO);
            });
        }
    }

    @Test
    void naoGeneralizaNcmOuPalavrasParaProibirAcessoriosEProdutosSemClasseRestrita() {
        var empresa = new EmpresaEntity();
        var categoriaFumigenos = new CategoriaProdutoEntity(empresa, "Fumígenos", true);
        for (var ncm : new String[]{null, "82041200", "24039100", "24039910", "24049100", "24049200"}) {
            var produto = produto("UN");
            produto.setClassificacaoOnline(ClassificacaoOnline.PERMITIDO);
            produto.setNcm(ncm);
            produto.setNome("Pipe wrench ou acessório vape");
            produto.setCategoria(categoriaFumigenos);

            assertThat(elegibilidade.avaliar(produto).elegivel()).as("NCM %s", ncm).isTrue();
            assertThat(elegibilidade.avaliar(produto).pendencias())
                    .noneMatch(p -> p.codigo().equals("PRODUTO_RESTRITO_NCM"));
        }
    }

    @Test
    void produtoComumAutomaticoSemNcmDispensaAprovacaoMesmoSemVinculo() {
        var produto = produto("UN");
        produto.setClassificacaoOnline(ClassificacaoOnline.AUTOMATICA);
        produto.setNome("Piteira de metal");
        produto.setNcm(null);

        var resultado = elegibilidade.avaliar(produto);

        assertThat(resultado.elegibilidadeOnline())
                .isEqualTo(ElegibilidadePublicacaoService.StatusOnline.APPROVED);
        assertThat(resultado.motivo()).isNull();
        assertThat(resultado.motivoElegibilidade()).isEqualTo("SEM_RESTRICAO_ESPECIFICA");
        assertThat(resultado.pendencias()).noneMatch(p -> p.codigo().equals("ELEGIBILIDADE_INDETERMINADA"));

        var publicadoExplicitamente = elegibilidade.avaliar(produto, true);
        assertThat(publicadoExplicitamente.elegivel()).isTrue();
        assertThat(publicadoExplicitamente.elegibilidadeOnline())
                .isEqualTo(ElegibilidadePublicacaoService.StatusOnline.APPROVED);
        assertThat(publicadoExplicitamente.motivoElegibilidade()).isEqualTo("SEM_RESTRICAO_ESPECIFICA");
        assertThat(produto.getClassificacaoOnline()).isEqualTo(ClassificacaoOnline.AUTOMATICA);
    }

    @Test
    void publicacaoOperacionalNaoAlteraDecisaoDeElegibilidade() {
        for (var classificacao : ClassificacaoOnline.values()) {
            for (var ncm : new String[]{null, "82041200", "24022000"}) {
                var produto = produto("UN");
                produto.setClassificacaoOnline(classificacao);
                produto.setNcm(ncm);

                var semPublicacao = elegibilidade.avaliar(produto, false);
                var comPublicacao = elegibilidade.avaliar(produto, true);

                assertThat(comPublicacao.elegibilidadeOnline())
                        .as("classificação %s, NCM %s", classificacao, ncm)
                        .isEqualTo(semPublicacao.elegibilidadeOnline());
                assertThat(comPublicacao.motivoElegibilidade())
                        .isEqualTo(semPublicacao.motivoElegibilidade());
                assertThat(produto.getClassificacaoOnline()).isEqualTo(classificacao);
                assertThat(produto.getNcm()).isEqualTo(ncm);
            }
        }
    }

    @Test
    void permitidoSemNcmContinuaAprovadoSemCertificacaoLegal() {
        var produto = produto("UN");
        produto.setNcm(null);
        produto.setClassificacaoOnline(ClassificacaoOnline.PERMITIDO);

        var resultado = elegibilidade.avaliar(produto);

        assertThat(resultado.elegivel()).isTrue();
        assertThat(resultado.elegibilidadeOnline())
                .isEqualTo(ElegibilidadePublicacaoService.StatusOnline.APPROVED);
        assertThat(resultado.motivoElegibilidade()).isEqualTo("SEM_RESTRICAO_ESPECIFICA");
    }

    @Test
    void classificacaoRestritaSemNcmRestritoNaoBloqueiaNemReclassificaProduto() {
        var produto = produto("UN");
        produto.setNcm("82041200");
        produto.setClassificacaoOnline(ClassificacaoOnline.RESTRITO);

        var resultado = elegibilidade.avaliar(produto);

        assertThat(resultado.elegivel()).isTrue();
        assertThat(resultado.motivo()).isNull();
        assertThat(resultado.elegibilidadeOnline())
                .isEqualTo(ElegibilidadePublicacaoService.StatusOnline.APPROVED);
        assertThat(elegibilidade.avaliarTodos(produto))
                .isEmpty();
        assertThat(produto.getClassificacaoOnline()).isEqualTo(ClassificacaoOnline.RESTRITO);
    }

    @Test
    void restricaoLegalPorNcmBloqueiaMesmoComClassificacaoPermitida() {
        var produto = produto("UN");
        produto.setNcm("24021000");
        produto.setClassificacaoOnline(ClassificacaoOnline.PERMITIDO);

        var resultado = elegibilidade.avaliar(produto);

        assertThat(resultado.motivo()).isEqualTo(ElegibilidadePublicacaoService.Motivo.PRODUTO_RESTRITO_NCM);
        assertThat(resultado.elegibilidadeOnline())
                .isEqualTo(ElegibilidadePublicacaoService.StatusOnline.RESTRICTED);
        assertThat(resultado.pendencias()).anySatisfy(p -> {
            assertThat(p.codigo()).isEqualTo("PRODUTO_RESTRITO_NCM");
            assertThat(p.informativo()).isFalse();
            assertThat(p.categoria()).isEqualTo(PendenciaPublicacaoLojaDTO.Categoria.RESTRICAO);
            assertThat(p.camposResponsaveis()).contains("NCM: 24021000");
            assertThat(p.acao()).isEqualTo(PendenciaPublicacaoLojaDTO.Acao.EDITAR_PRODUTO);
        });
    }

    @Test
    void cadastroIncompletoEEstoqueZeradoSaoAvisosInformativos() {
        var empresa = new EmpresaEntity();
        empresa.setControlaEstoque(true);
        var produto = produto("UN");
        produto.setClassificacaoOnline(ClassificacaoOnline.PERMITIDO);
        produto.setEmpresa(empresa);
        produto.setEstoqueAtual(BigDecimal.ZERO);

        var resultado = elegibilidade.avaliar(produto);

        assertThat(resultado.elegivel()).isTrue();
        assertThat(resultado.pendencias()).extracting(p -> p.codigo())
                .contains("IMAGEM_AUSENTE", "CATEGORIA_AUSENTE", "ESTOQUE_ZERADO");
        assertThat(resultado.pendencias()).allSatisfy(p -> assertThat(p.informativo()).isTrue());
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

    private ProdutoEntity produto(String unidade) {
        var produto = new ProdutoEntity();
        produto.setNome("Produto de teste");
        produto.setUnidadeMedida(unidade);
        produto.setPrecoVenda(new BigDecimal("10.00"));
        produto.setAtivo(true);
        produto.setClassificacaoOnline(ClassificacaoOnline.PERMITIDO);
        return produto;
    }
}
