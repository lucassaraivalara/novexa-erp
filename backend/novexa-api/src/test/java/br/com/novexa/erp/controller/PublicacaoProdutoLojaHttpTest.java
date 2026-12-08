package br.com.novexa.erp.controller;

import br.com.novexa.erp.entity.*;
import br.com.novexa.erp.repository.*;
import br.com.novexa.erp.service.JwtService;
import br.com.novexa.erp.service.CatalogoPublicoLojaService;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.*;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.annotation.Propagation;
import java.math.BigDecimal;
import java.util.*;
import java.util.concurrent.*;
import static org.assertj.core.api.Assertions.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest(properties={"spring.datasource.url=${NOVEXA_TEST_DB_URL:jdbc:h2:mem:publicacao-admin;MODE=PostgreSQL;DB_CLOSE_DELAY=-1;LOCK_TIMEOUT=10000}",
        "spring.datasource.username=${NOVEXA_TEST_DB_USER:sa}", "spring.datasource.password=${NOVEXA_TEST_DB_PASSWORD:}",
        "spring.datasource.driver-class-name=${NOVEXA_TEST_DB_DRIVER:org.h2.Driver}",
        "spring.jpa.hibernate.ddl-auto=${NOVEXA_TEST_DDL_AUTO:create-drop}",
        "spring.flyway.enabled=${NOVEXA_TEST_FLYWAY_ENABLED:false}",
        "novexa.jwt.secret=01234567890123456789012345678901", "novexa.jwt.expiration-ms=60000"})
@AutoConfigureMockMvc
@Transactional
@TestMethodOrder(MethodOrderer.OrderAnnotation.class)
class PublicacaoProdutoLojaHttpTest {
    @Autowired MockMvc mvc;
    @Autowired ObjectMapper json;
    @Autowired EmpresaRepository empresas;
    @Autowired LojaVirtualRepository lojas;
    @Autowired ProdutoRepository produtos;
    @Autowired UsuarioRepository usuarios;
    @Autowired ProdutoAuditoriaRepository auditoria;
    @Autowired PublicacaoProdutoLojaRepository publicacoes;
    @Autowired CategoriaProdutoRepository categorias;
    @Autowired JwtService jwt;
    @Autowired CatalogoPublicoLojaService catalogoPublico;
    private final Map<Long, CategoriaProdutoEntity> categoriasPadrao = new HashMap<>();
    EmpresaEntity empresa, outra;
    LojaVirtualEntity loja, segunda, alheia;
    ProdutoEntity produto;
    String token, tokenB;

    @BeforeEach void preparar() {
        categoriasPadrao.clear();
        empresa=empresa(); outra=empresa();
        var cpfA = Long.toString(ThreadLocalRandom.current().nextLong(10_000_000_000L, 100_000_000_000L));
        var cpfB = Long.toString(ThreadLocalRandom.current().nextLong(10_000_000_000L, 100_000_000_000L));
        token=br.com.novexa.erp.support.AutenticacaoTeste.token(usuarios,jwt,empresa,PerfilUsuario.ADMIN,cpfA);
        tokenB=br.com.novexa.erp.support.AutenticacaoTeste.token(usuarios,jwt,outra,PerfilUsuario.OPERADOR,cpfB);
        loja=loja(empresa); segunda=loja(empresa); alheia=loja(outra);
        produto=produto(empresa);
    }

    @Test void listaAdministrativaExponeDadosComerciaisEFiltrosAntesDaPaginacao() throws Exception {
        produto.setCodigoInterno("SKU-AGUA");
        produto.setCodigoBarras("7891234567890");
        var categoria = categorias.saveAndFlush(new CategoriaProdutoEntity(empresa, "Bebidas", true));
        produto.setCategoria(categoria);
        produtos.saveAndFlush(produto);
        var pendente=produto(empresa); pendente.setAtivo(false); pendente.setPrecoVenda(BigDecimal.ZERO);
        pendente.setComposto(true); produtos.saveAndFlush(pendente);
        var outroElegivel=produto(empresa); outroElegivel.setCodigoInterno("SKU-OUTRO"); produtos.saveAndFlush(outroElegivel);
        alterar(loja, produto, true);

        mvc.perform(get(base(loja)).header("Authorization", token).param("situacao", "PUBLICADOS")
                        .param("busca", "SKU-AGUA").param("size", "1"))
                .andExpect(status().isOk()).andExpect(jsonPath("$.totalItems").value(1))
                .andExpect(jsonPath("$.items[0].codigoInterno").value("SKU-AGUA"))
                .andExpect(jsonPath("$.items[0].codigoBarras").value("7891234567890"))
                .andExpect(jsonPath("$.items[0].unidadeMedida").value("UN"))
                .andExpect(jsonPath("$.items[0].precoVenda").value(10))
                .andExpect(jsonPath("$.items[0].modalidadeVenda").doesNotExist())
                .andExpect(jsonPath("$.items[0].categoriaId").value(categoria.getId()))
                .andExpect(jsonPath("$.items[0].categoriaNome").value("Bebidas"))
                .andExpect(jsonPath("$.items[0].publicado").value(true));
        mvc.perform(get(base(loja)).header("Authorization", token).param("situacao", "DISPONIVEIS").param("size", "1"))
                .andExpect(status().isOk()).andExpect(jsonPath("$.totalItems").value(1));
        mvc.perform(get(base(loja)).header("Authorization", token).param("situacao", "PENDENTES"))
                .andExpect(status().isOk()).andExpect(jsonPath("$.totalItems").value(1))
                .andExpect(jsonPath("$.items[0].motivo").value("PRODUTO_INATIVO"))
                .andExpect(jsonPath("$.items[0].pendencias.length()").value(3))
                .andExpect(jsonPath("$.items[0].pendencias[0].categoria").value("CADASTRO"))
                .andExpect(jsonPath("$.items[0].pendencias[1].titulo").value("Preço de venda inválido"))
                .andExpect(jsonPath("$.items[0].pendencias[2].categoria").value("RESTRICAO"))
                .andExpect(jsonPath("$.items[0].pendencias[2].acao").value("NENHUMA"));
        mvc.perform(get(base(loja)).header("Authorization", tokenB).param("situacao", "PUBLICADOS"))
                .andExpect(status().isNotFound());
    }

    @Test void ncmLegalmenteRestritoNaoPublicaEContinuaForaDoCatalogo() throws Exception {
        produto.setNcm("24022000");
        produtos.saveAndFlush(produto);

        vincularPublicado(loja, produto);
        mvc.perform(get("/v1/public/lojas/" + loja.getPublicId() + "/catalogo"))
                .andExpect(status().isOk()).andExpect(jsonPath("$.produtos.length()").value(0));
        vinculo(loja).setPublicado(false);
        publicacoes.saveAndFlush(vinculo(loja));

        alterar(loja, produto, true)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.sucesso").value(false))
                .andExpect(jsonPath("$.motivo").value("PRODUTO_RESTRITO_NCM"));

        mvc.perform(get(base(loja)).header("Authorization", token).param("situacao", "PUBLICADOS"))
                .andExpect(status().isOk()).andExpect(jsonPath("$.totalItems").value(0));
        mvc.perform(get(base(loja)).header("Authorization", token).param("situacao", "PENDENTES"))
                .andExpect(status().isOk()).andExpect(jsonPath("$.items[0].motivo").value("PRODUTO_RESTRITO_NCM"))
                .andExpect(jsonPath("$.items[0].pendencias[0].camposResponsaveis[0]").value("NCM: 24022000"));
    }

    @Test void cardsUsamTotaisDaLojaEPublicamProdutoSemDescricaoDiretamente() throws Exception {
        produto.setDescricao(null);
        produto.setCodigoInterno("SEM-DESC");
        produtos.saveAndFlush(produto);
        var semImagem = produto(empresa);
        semImagem.setCodigoInterno("SEM-IMG");
        semImagem.setImagemPath(null);
        produtos.saveAndFlush(semImagem);
        var semAmbos = produto(empresa);
        semAmbos.setCodigoInterno("SEM-AMBOS");
        semAmbos.setDescricao("  ");
        semAmbos.setImagemPath(" \t ");
        produtos.saveAndFlush(semAmbos);
        var bloqueado = produto(empresa);
        bloqueado.setImagemPath(null);
        bloqueado.setPrecoVenda(BigDecimal.ZERO);
        produtos.saveAndFlush(bloqueado);
        produto(outra);
        alterar(loja, semImagem, true).andExpect(jsonPath("$.sucesso").value(true));

        mvc.perform(get(base(loja) + "/resumo").header("Authorization", token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.publicados").value(1))
                .andExpect(jsonPath("$.naoPublicados").value(3))
                .andExpect(jsonPath("$.comAvisosOuBloqueios").value(3))
                .andExpect(jsonPath("$.semImagem").value(3));
        for (var filtro : Map.of("PUBLICADOS", 1, "NAO_PUBLICADOS", 3, "PENDENTES", 3,
                "SEM_IMAGEM", 3, "DISPONIVEIS", 2).entrySet()) {
            mvc.perform(get(base(loja)).header("Authorization", token).param("situacao", filtro.getKey())
                            .param("size", "1").param("sort", "id,asc"))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.totalItems").value(filtro.getValue()))
                    .andExpect(jsonPath("$.items.length()").value(1));
            mvc.perform(get(base(loja)).header("Authorization", tokenB).param("situacao", filtro.getKey()))
                    .andExpect(status().isNotFound());
        }
        mvc.perform(get(base(loja)).header("Authorization", token).param("situacao", "SEM_IMAGEM")
                        .param("busca", "SEM-IMG"))
                .andExpect(status().isOk()).andExpect(jsonPath("$.totalItems").value(1))
                .andExpect(jsonPath("$.items[0].publicado").value(true))
                .andExpect(jsonPath("$.items[0].pendencias[0].titulo").value("Sem imagem"));
        mvc.perform(get(base(loja)).header("Authorization", token).param("situacao", "SEM_IMAGEM")
                        .param("busca", "SEM-AMBOS"))
                .andExpect(status().isOk()).andExpect(jsonPath("$.totalItems").value(1))
                .andExpect(jsonPath("$.items[0].pendencias.length()").value(1));
        mvc.perform(get(base(segunda)).header("Authorization", token).param("situacao", "NAO_PUBLICADOS"))
                .andExpect(status().isOk()).andExpect(jsonPath("$.totalItems").value(4));
        mvc.perform(get(base(loja)).header("Authorization", token).param("situacao", "PENDENTES")
                        .param("busca", "SEM-DESC"))
                .andExpect(status().isOk()).andExpect(jsonPath("$.totalItems").value(0));

        alterar(loja, produto, true).andExpect(jsonPath("$.sucesso").value(true));
        alterar(loja, semImagem, false).andExpect(jsonPath("$.sucesso").value(true));
        semAmbos.setImagemPath("fixture-image");
        produtos.saveAndFlush(semAmbos);
        mvc.perform(get(base(loja) + "/resumo").header("Authorization", token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.publicados").value(1))
                .andExpect(jsonPath("$.naoPublicados").value(3))
                .andExpect(jsonPath("$.comAvisosOuBloqueios").value(2))
                .andExpect(jsonPath("$.semImagem").value(2));
    }

    @Test void consultaEPaginaNaoPublicamAutomaticamenteEOmitemDadosInternos() throws Exception {
        mvc.perform(get(base(loja)).header("Authorization",token)).andExpect(status().isOk())
                .andExpect(jsonPath("$.totalItems").value(1)).andExpect(jsonPath("$.items[0].publicado").value(false))
                .andExpect(jsonPath("$.items[0].imagemUrl").doesNotExist())
                .andExpect(jsonPath("$.items[0].precoCusto").doesNotExist()).andExpect(jsonPath("$.items[0].empresaId").doesNotExist());
        assertThat(publicacoes.findByEmpresa_IdAndLoja_IdAndProduto_Id(empresa.getId(),loja.getId(),produto.getId())).isEmpty();
        alterar(loja,produto,false).andExpect(jsonPath("$.publicado").value(false));
        assertThat(vinculo(loja).isPublicado()).isFalse();
    }

    @Test void publicaDespublicaPorLojaSemDuplicarOuReauditarRepeticao() throws Exception {
        alterar(loja,produto,true).andExpect(jsonPath("$.sucesso").value(true)).andExpect(jsonPath("$.alterado").value(true));
        String productRef = vinculo(loja).getProductRef();
        alterar(loja,produto,true).andExpect(jsonPath("$.alterado").value(false));
        assertThat(auditoria.findByEmpresaIdAndProdutoIdOrderByDataHoraDescIdDesc(empresa.getId(),produto.getId())).hasSize(1);
        mvc.perform(get(base(segunda)+"/"+produto.getId()).header("Authorization",token))
                .andExpect(jsonPath("$.publicado").value(false));
        alterar(segunda,produto,true);
        alterar(loja,produto,false).andExpect(jsonPath("$.publicado").value(false));
        assertThat(vinculo(loja).getProductRef()).isEqualTo(productRef);
        alterar(loja,produto,true);
        assertThat(vinculo(loja).getProductRef()).isEqualTo(productRef);
        assertThat(vinculo(segunda).isPublicado()).isTrue();
        assertThat(produtos.findById(produto.getId()).orElseThrow().getEstoqueAtual()).isEqualByComparingTo("2.500");
        assertThat(produtos.findById(produto.getId()).orElseThrow().getPrecoVenda()).isEqualByComparingTo("10");
        assertThat(publicacoes.findAllByEmpresa_IdAndProduto_IdOrderByLoja_IdAsc(empresa.getId(),produto.getId())).hasSize(2);
    }

    @Test void produtoAutomaticoSemNcmPublicaComAcaoNormalSemReclassificar() throws Exception {
        produto.setClassificacaoOnline(ClassificacaoOnline.AUTOMATICA);
        produto.setNcm(null);
        produtos.saveAndFlush(produto);

        mvc.perform(get(base(loja) + "/" + produto.getId()).header("Authorization", token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.publicado").value(false))
                .andExpect(jsonPath("$.exposicaoPermitida").value(true))
                .andExpect(jsonPath("$.disponibilidade.elegibilidade.elegibilidadeOnline").value("APPROVED"));

        var operador = br.com.novexa.erp.support.AutenticacaoTeste.token(usuarios, jwt, empresa,
                PerfilUsuario.OPERADOR,
                Long.toString(ThreadLocalRandom.current().nextLong(10_000_000_000L, 100_000_000_000L)));
        mvc.perform(put(base(loja) + "/" + produto.getId() + "/publicacao")
                        .header("Authorization", operador).contentType(MediaType.APPLICATION_JSON)
                        .content("{\"publicado\":true}"))
                .andExpect(status().isOk()).andExpect(jsonPath("$.sucesso").value(true))
                .andExpect(jsonPath("$.publicado").value(true));

        var atualizado = produtos.findByIdAndEmpresaId(produto.getId(), empresa.getId()).orElseThrow();
        assertThat(atualizado.getClassificacaoOnline()).isEqualTo(ClassificacaoOnline.AUTOMATICA);
        assertThat(atualizado.getClassificacaoOnlineRevisorId()).isNull();
        assertThat(atualizado.getClassificacaoOnlineRevisadoEm()).isNull();
        assertThat(auditoria.findByEmpresaIdAndProdutoIdOrderByDataHoraDescIdDesc(empresa.getId(), produto.getId()))
                .anySatisfy(registro -> assertThat(registro.campo).startsWith("publicacao_loja_"));

        // A transação externa do teste não confirma; a unidade do catálogo cobre a invalidação afterCommit.
        catalogoPublico.invalidarEmpresa(empresa.getId());
        mvc.perform(get("/v1/public/lojas/" + loja.getPublicId() + "/catalogo"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.produtos.length()").value(1))
                .andExpect(jsonPath("$.produtos[0].elegibilidadeOnline").value("APPROVED"))
                .andExpect(jsonPath("$.produtos[0].motivoElegibilidade").value("SEM_RESTRICAO_ESPECIFICA"));

        mvc.perform(put(base(loja) + "/" + produto.getId() + "/publicacao").header("Authorization", operador)
                        .contentType(MediaType.APPLICATION_JSON).content("{\"publicado\":false}"))
                .andExpect(status().isOk()).andExpect(jsonPath("$.sucesso").value(true))
                .andExpect(jsonPath("$.publicado").value(false));
        catalogoPublico.invalidarEmpresa(empresa.getId());
        mvc.perform(get("/v1/public/lojas/" + loja.getPublicId() + "/catalogo"))
                .andExpect(status().isOk()).andExpect(jsonPath("$.produtos.length()").value(0));

        mvc.perform(put(base(loja) + "/" + produto.getId() + "/publicacao").header("Authorization", operador)
                        .contentType(MediaType.APPLICATION_JSON).content("{\"publicado\":true}"))
                .andExpect(status().isOk()).andExpect(jsonPath("$.sucesso").value(true));
        catalogoPublico.invalidarEmpresa(empresa.getId());
        mvc.perform(get("/v1/public/lojas/" + loja.getPublicId() + "/catalogo"))
                .andExpect(status().isOk()).andExpect(jsonPath("$.produtos.length()").value(1));
    }

    @Test void publicacaoNormalNaoRemoveRestricaoHistoricaNemPublicaVinculoAusente() throws Exception {
        produto.setClassificacaoOnline(ClassificacaoOnline.RESTRITO);
        produto.setClassificacaoOnlineJustificativa("Restrição registrada anteriormente");
        produtos.saveAndFlush(produto);

        alterar(loja, produto, true)
                .andExpect(jsonPath("$.sucesso").value(false))
                .andExpect(jsonPath("$.motivo").value("PRODUTO_RESTRITO"));

        var preservado = produtos.findByIdAndEmpresaId(produto.getId(), empresa.getId()).orElseThrow();
        assertThat(preservado.getClassificacaoOnline()).isEqualTo(ClassificacaoOnline.RESTRITO);
        assertThat(preservado.getClassificacaoOnlineJustificativa())
                .isEqualTo("Restrição registrada anteriormente");
        assertThat(publicacoes.findByEmpresa_IdAndLoja_IdAndProduto_Id(
                empresa.getId(), loja.getId(), produto.getId())).isEmpty();
    }

    @Test void vinculoLegadoAtivoPreservaAutorizacaoSemReclassificarProduto() throws Exception {
        produto.setClassificacaoOnline(ClassificacaoOnline.AUTOMATICA);
        produtos.saveAndFlush(produto);
        vincularPublicado(loja, produto);

        mvc.perform(get(base(loja) + "/resumo").header("Authorization", token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.publicados").value(1))
                .andExpect(jsonPath("$.naoPublicados").value(0));
        mvc.perform(get(base(loja) + "/" + produto.getId()).header("Authorization", token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.publicado").value(true))
                .andExpect(jsonPath("$.publicacaoAtiva").value(true))
                .andExpect(jsonPath("$.exposicaoPermitida").value(true))
                .andExpect(jsonPath("$.disponibilidade.elegibilidade.elegibilidadeOnline").value("APPROVED"));
        assertThat(vinculo(loja).isPublicado()).isTrue();
        alterar(loja, produto, true)
                .andExpect(jsonPath("$.sucesso").value(true))
                .andExpect(jsonPath("$.publicado").value(true))
                .andExpect(jsonPath("$.alterado").value(false));
        assertThat(vinculo(loja).isPublicado()).isTrue();
        mvc.perform(get("/v1/public/lojas/" + loja.getPublicId() + "/catalogo"))
                .andExpect(status().isOk()).andExpect(jsonPath("$.produtos.length()").value(1))
                .andExpect(jsonPath("$.produtos[0].elegibilidadeOnline").value("APPROVED"));
        assertThat(produtos.findById(produto.getId()).orElseThrow().getClassificacaoOnline())
                .isEqualTo(ClassificacaoOnline.AUTOMATICA);
    }

    @Test void loteParcialRetornaCadaMotivoSemRevelarEmpresaAlheia() throws Exception {
        produto.setImagemPath(null);
        produtos.saveAndFlush(produto);
        var inativo=produto(empresa); inativo.setAtivo(false); produtos.saveAndFlush(inativo);
        var fracao=produto(empresa); fracao.setUnidadeMedida("KG"); produtos.saveAndFlush(fracao);
        var legado=produto(empresa); legado.setUnidadeMedida("UN-CUSTOM"); produtos.saveAndFlush(legado);
        var kit=produto(empresa); kit.setComposto(true); produtos.saveAndFlush(kit);
        var preco=produto(empresa); preco.setPrecoVenda(BigDecimal.ZERO); produtos.saveAndFlush(preco);
        var tabaco=produto(empresa); tabaco.setNcm("24022000"); produtos.saveAndFlush(tabaco);
        var comumSemNcm=produto(empresa); comumSemNcm.setClassificacaoOnline(ClassificacaoOnline.AUTOMATICA); produtos.saveAndFlush(comumSemNcm);
        var externo=produto(outra);
        var ids=List.of(produto.getId(),inativo.getId(),fracao.getId(),legado.getId(),kit.getId(),preco.getId(),tabaco.getId(),comumSemNcm.getId(),externo.getId(),Long.MAX_VALUE);
        mvc.perform(put(base(loja)+"/publicacoes").header("Authorization",token).contentType(MediaType.APPLICATION_JSON)
                .content(json.writeValueAsBytes(Map.of("produtoIds",ids,"publicado",true))))
                .andExpect(status().isOk()).andExpect(jsonPath("$[0].sucesso").value(true))
                .andExpect(jsonPath("$[0].pendencias[0].codigo").value("IMAGEM_AUSENTE"))
                .andExpect(jsonPath("$[0].pendencias[0].informativo").value(true))
                .andExpect(jsonPath("$[1].motivo").value("PRODUTO_INATIVO"))
                .andExpect(jsonPath("$[2].sucesso").value(true))
                .andExpect(jsonPath("$[3].sucesso").value(true))
                .andExpect(jsonPath("$[4].motivo").value("PRODUTO_COMPOSTO"))
                .andExpect(jsonPath("$[5].motivo").value("PRECO_INVALIDO"))
                .andExpect(jsonPath("$[6].motivo").value("PRODUTO_RESTRITO_NCM"))
                .andExpect(jsonPath("$[7].sucesso").value(true))
                .andExpect(jsonPath("$[7].publicado").value(true))
                .andExpect(jsonPath("$[8].motivo").value("PRODUTO_NAO_ENCONTRADO"))
                .andExpect(jsonPath("$[9].motivo").value("PRODUTO_NAO_ENCONTRADO"));
        assertThat(publicacoes.findAllByEmpresa_IdAndLoja_IdOrderByProduto_IdAsc(empresa.getId(),loja.getId())).hasSize(4);
        mvc.perform(put(base(loja)+"/publicacoes").header("Authorization",token).contentType(MediaType.APPLICATION_JSON)
                .content(json.writeValueAsBytes(Map.of("produtoIds",List.of(produto.getId(),comumSemNcm.getId()),"publicado",false))))
                .andExpect(status().isOk()).andExpect(jsonPath("$[0].publicado").value(false))
                .andExpect(jsonPath("$[1].publicado").value(false));
        assertThat(produtos.findById(comumSemNcm.getId()).orElseThrow().getClassificacaoOnline())
                .isEqualTo(ClassificacaoOnline.AUTOMATICA);
    }

    @Test void escopaLojaProdutoELoteEExigeSessao() throws Exception {
        mvc.perform(get(base(loja))).andExpect(status().isUnauthorized());
        mvc.perform(put(base(loja)+"/"+produto.getId()+"/publicacao").contentType(MediaType.APPLICATION_JSON).content("{\"publicado\":true}"))
                .andExpect(status().isUnauthorized());
        mvc.perform(get(base(loja)).header("Authorization",tokenB)).andExpect(status().isNotFound());
        mvc.perform(put(base(alheia)+"/"+produto.getId()+"/publicacao").header("Authorization",token).contentType(MediaType.APPLICATION_JSON)
                .content("{\"publicado\":true}")).andExpect(status().isNotFound());
        var externo=produto(outra);
        mvc.perform(put(base(loja)+"/"+externo.getId()+"/publicacao").header("Authorization",token).contentType(MediaType.APPLICATION_JSON)
                .content("{\"publicado\":true}")).andExpect(status().isNotFound());
        for (var payload : List.of("{}","{\"produtoIds\":[],\"publicado\":true}",
                json.writeValueAsString(Map.of("produtoIds",List.of(produto.getId(),produto.getId()),"publicado",true)))) {
            mvc.perform(put(base(loja)+"/publicacoes").header("Authorization",token).contentType(MediaType.APPLICATION_JSON).content(payload))
                    .andExpect(status().isBadRequest());
        }
        assertThat(publicacoes.findAllByEmpresa_IdAndLoja_IdOrderByProduto_IdAsc(empresa.getId(),loja.getId())).isEmpty();
    }

    @Test void inativacaoDespublicaTodasAsLojasEReativacaoExigeAcaoExplicita() throws Exception {
        alterar(loja,produto,true); alterar(segunda,produto,true);
        mvc.perform(delete("/produtos/"+produto.getId()).header("Authorization",token)).andExpect(status().isNoContent());
        assertThat(vinculo(loja).isPublicado()).isFalse(); assertThat(vinculo(segunda).isPublicado()).isFalse();
        atualizarProduto(10,true);
        assertThat(vinculo(loja).isPublicado()).isFalse(); assertThat(vinculo(segunda).isPublicado()).isFalse();
        alterar(loja,produto,true).andExpect(jsonPath("$.sucesso").value(true));
        var trilha=auditoria.findByEmpresaIdAndProdutoIdOrderByDataHoraDescIdDesc(empresa.getId(),produto.getId());
        assertThat(trilha.stream().filter(a -> a.campo.startsWith("publicacao_loja_")).toList()).hasSize(5)
                .allSatisfy(a -> {assertThat(a.usuario).isNotNull(); assertThat(a.dataHora).isNotNull();});
    }

    @Test void inativacaoContinuaDespublicandoVinculoLegadoMesmoComElegibilidadeIndeterminada() throws Exception {
        produto.setClassificacaoOnline(ClassificacaoOnline.AUTOMATICA);
        produtos.saveAndFlush(produto);
        vincularPublicado(loja, produto);

        mvc.perform(delete("/produtos/" + produto.getId()).header("Authorization", token))
                .andExpect(status().isNoContent());

        assertThat(vinculo(loja).isPublicado()).isFalse();
    }

    @Test void precoInvalidoExigeRepublicacaoMasPrecoValidoNovoPreservaVinculo() throws Exception {
        alterar(loja,produto,true); atualizarProduto(12,true);
        assertThat(vinculo(loja).isPublicado()).isTrue();
        atualizarProduto(0,true); assertThat(vinculo(loja).isPublicado()).isFalse();
        alterar(loja,produto,true).andExpect(jsonPath("$.sucesso").value(false)).andExpect(jsonPath("$.motivo").value("PRECO_INVALIDO"));
        atualizarProduto(15,true); assertThat(vinculo(loja).isPublicado()).isFalse();
    }

    @Test void esgotadoContinuaPublicavelMasInelegivelNuncaPodeSerExposto() throws Exception {
        produto.setEstoqueAtual(new BigDecimal("0.250")); produtos.saveAndFlush(produto);
        alterar(loja,produto,true).andExpect(jsonPath("$.sucesso").value(true));
        mvc.perform(get(base(loja)+"/"+produto.getId()).header("Authorization",token)).andExpect(status().isOk())
                .andExpect(jsonPath("$.exposicaoPermitida").value(true))
                .andExpect(jsonPath("$.disponibilidade.disponibilidade").value("SOLD_OUT"));
        produto.setAtivo(false); produtos.saveAndFlush(produto);
        mvc.perform(get(base(loja)+"/"+produto.getId()).header("Authorization",token))
                .andExpect(jsonPath("$.exposicaoPermitida").value(false)).andExpect(jsonPath("$.motivo").value("PRODUTO_INATIVO"));
    }

    @Test void catalogoPublicoExigeSomenteUuidEExpoeAllowlistPorLojaComEtag() throws Exception {
        alterar(loja, produto, true);
        produto.setEstoqueAtual(BigDecimal.ZERO);
        produtos.saveAndFlush(produto);
        var deOutraLoja = produto(empresa);
        alterar(segunda, deOutraLoja, true);
        var disponivel = produto(empresa);
        alterar(loja, disponivel, true);
        var inelegivel = produto(empresa);
        inelegivel.setComposto(true);
        produtos.saveAndFlush(inelegivel);
        vincularPublicado(loja, inelegivel);

        String caminho = "/v1/public/lojas/" + loja.getPublicId() + "/catalogo";
        var resposta = mvc.perform(get(caminho)).andExpect(status().isOk())
                .andExpect(header().exists("ETag"))
                .andExpect(header().string("Cache-Control", org.hamcrest.Matchers.containsString("max-age=60")))
                .andExpect(jsonPath("$.produtos.length()").value(2))
                .andExpect(jsonPath("$.produtos[0].productRef").value(vinculo(loja).getProductRef()))
                .andExpect(jsonPath("$.produtos[0].produtoId").doesNotExist())
                .andExpect(jsonPath("$.produtos[0].nome").value("Produto"))
                .andExpect(jsonPath("$.produtos[0].unidadeMedida").value("UN"))
                .andExpect(jsonPath("$.produtos[0].preco").value(10))
                .andExpect(jsonPath("$.produtos[0].disponibilidade").value("SOLD_OUT"))
                .andExpect(jsonPath("$.produtos[0].quantidadeMaxima").value(0))
                .andExpect(jsonPath("$.produtos[1].productRef").value(
                        publicacoes.findByEmpresa_IdAndLoja_IdAndProduto_Id(empresa.getId(), loja.getId(), disponivel.getId())
                                .orElseThrow().getProductRef()))
                .andExpect(jsonPath("$.produtos[1].disponibilidade").value("AVAILABLE"))
                .andExpect(jsonPath("$.produtos[0].precoCusto").doesNotExist())
                .andExpect(jsonPath("$.produtos[0].fornecedor").doesNotExist())
                .andExpect(jsonPath("$.empresaId").doesNotExist())
                .andReturn().getResponse();
        assertThat(vinculo(loja).getProductRefExpostoEm()).isNotNull();
        mvc.perform(get(caminho).header("If-None-Match", resposta.getHeader("ETag")))
                .andExpect(status().isNotModified()).andExpect(content().string(""));
        mvc.perform(get("/lojas-virtuais/" + loja.getId() + "/produtos"))
                .andExpect(status().isUnauthorized());
        mvc.perform(get("/v1/public/lojas/" + segunda.getPublicId() + "/catalogo"))
                .andExpect(status().isOk()).andExpect(jsonPath("$.produtos.length()").value(1))
                .andExpect(jsonPath("$.produtos[0].productRef").value(
                        publicacoes.findByEmpresa_IdAndLoja_IdAndProduto_Id(empresa.getId(), segunda.getId(), deOutraLoja.getId())
                                .orElseThrow().getProductRef()))
                .andExpect(jsonPath("$.produtos[0].produtoId").doesNotExist());
        var lojaInativa = loja(empresa);
        lojaInativa.setAtivo(false);
        lojas.saveAndFlush(lojaInativa);
        mvc.perform(get("/v1/public/lojas/" + lojaInativa.getPublicId() + "/catalogo"))
                .andExpect(status().isNotFound());
    }

    @Test void termosTextuaisNaoBloqueiamPublicacaoERestritoLegadoContinuaBloqueado() throws Exception {
        produto.setCategoria(categorias.saveAndFlush(new CategoriaProdutoEntity(empresa, "Fumígenos", true)));
        produto.setNome("Vape Piteira de metal");
        produtos.saveAndFlush(produto);

        alterar(loja, produto, true).andExpect(jsonPath("$.sucesso").value(true))
                .andExpect(jsonPath("$.publicado").value(true))
                .andExpect(jsonPath("$.classificacaoOnline").doesNotExist());
        assertThat(vinculo(loja).isPublicado()).isTrue();

        var caminho = "/v1/public/lojas/" + loja.getPublicId() + "/catalogo";
        mvc.perform(get(caminho)).andExpect(status().isOk()).andExpect(jsonPath("$.produtos.length()").value(1));

        produto.setClassificacaoOnline(ClassificacaoOnline.RESTRITO);
        produtos.saveAndFlush(produto);
        catalogoPublico.invalidarEmpresa(empresa.getId());
        mvc.perform(get(caminho)).andExpect(status().isOk()).andExpect(jsonPath("$.produtos.length()").value(0));
        alterar(loja, produto, true).andExpect(jsonPath("$.sucesso").value(false))
                .andExpect(jsonPath("$.motivo").value("PRODUTO_RESTRITO"));
        assertThat(vinculo(loja).isPublicado()).isFalse();
    }

    @Test void avisoInformativoNaoExigeConfirmacaoERequestAntigoEhTolerado() throws Exception {
        produto.setDescricao(null);
        produto.setImagemPath(null);
        produto.setCategoria(null);
        produtos.saveAndFlush(produto);

        mvc.perform(put(base(loja) + "/" + produto.getId() + "/publicacao").header("Authorization", token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json.writeValueAsBytes(Map.of("publicado", true, "confirmarAvisos", false))))
                .andExpect(status().isOk()).andExpect(jsonPath("$.sucesso").value(true))
                .andExpect(jsonPath("$.publicado").value(true))
                .andExpect(jsonPath("$.pendencias.length()").value(2))
                .andExpect(jsonPath("$.pendencias[0].codigo").value("IMAGEM_AUSENTE"))
                .andExpect(jsonPath("$.pendencias[0].informativo").value(true))
                .andExpect(jsonPath("$.pendencias[0].confirmavel").value(true));
        assertThat(auditoria.findByEmpresaIdAndProdutoIdOrderByDataHoraDescIdDesc(empresa.getId(), produto.getId()))
                .noneMatch(a -> a.campo.equals("publicacao_aviso_confirmado"));
    }

    @Test void endpointAntigoDeRevisaoNaoGravaClassificacao() throws Exception {
        produto.setNome("Piteira de metal");
        produto.setCategoria(categorias.saveAndFlush(new CategoriaProdutoEntity(empresa, "Fumígenos", true)));
        produto.setClassificacaoOnline(ClassificacaoOnline.AUTOMATICA);
        produtos.saveAndFlush(produto);

        mvc.perform(put(base(loja) + "/" + produto.getId() + "/classificacao-online")
                        .header("Authorization", token).contentType(MediaType.APPLICATION_JSON)
                        .content(json.writeValueAsBytes(Map.of("classificacao", "RESTRITO",
                                "justificativa", "Tentativa de revisar pela rota removida."))))
                .andExpect(status().isNotFound());
        assertThat(produtos.findById(produto.getId()).orElseThrow().getClassificacaoOnline())
                .isEqualTo(ClassificacaoOnline.AUTOMATICA);
        assertThat(auditoria.findByEmpresaIdAndProdutoIdOrderByDataHoraDescIdDesc(empresa.getId(), produto.getId()))
                .noneMatch(a -> a.campo.equals("classificacao_online"));
    }

    private void vincularPublicado(LojaVirtualEntity lojaDestino, ProdutoEntity produtoDestino) {
        var vinculo = new PublicacaoProdutoLojaEntity();
        vinculo.setEmpresa(empresa); vinculo.setLoja(lojaDestino); vinculo.setProduto(produtoDestino); vinculo.setPublicado(true);
        publicacoes.saveAndFlush(vinculo);
    }

    @Test void lojaInativaRecusaPublicacaoMasPermiteDespublicar() throws Exception {
        alterar(loja,produto,true); loja.setAtivo(false); lojas.saveAndFlush(loja);
        mvc.perform(get(base(loja)).header("Authorization", token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.items[0].pendencias[0].codigo").value("LOJA_INATIVA"))
                .andExpect(jsonPath("$.items[0].pendencias[0].categoria").value("LOJA"))
                .andExpect(jsonPath("$.items[0].pendencias[0].acao").value("ATIVAR_LOJA"));
        alterar(loja,produto,true).andExpect(jsonPath("$.sucesso").value(false)).andExpect(jsonPath("$.motivo").value("LOJA_INATIVA"));
        alterar(loja,produto,false).andExpect(jsonPath("$.sucesso").value(true));
    }

    @Test void lojaInativaNaoClassificaProdutoComoProntoParaPublicar() throws Exception {
        loja.setAtivo(false); lojas.saveAndFlush(loja);
        mvc.perform(get(base(loja)).header("Authorization", token).param("situacao", "DISPONIVEIS"))
                .andExpect(status().isOk()).andExpect(jsonPath("$.totalItems").value(0));
        mvc.perform(get(base(loja)).header("Authorization", token).param("situacao", "TODOS"))
                .andExpect(status().isOk()).andExpect(jsonPath("$.totalItems").value(1))
                .andExpect(jsonPath("$.items[0].pendencias[0].codigo").value("LOJA_INATIVA"));
        mvc.perform(get(base(loja)).header("Authorization", token).param("situacao", "PENDENTES"))
                .andExpect(status().isOk()).andExpect(jsonPath("$.totalItems").value(1))
                .andExpect(jsonPath("$.items[0].pendencias[0].codigo").value("LOJA_INATIVA"));
    }

    // A execução concorrente não tem rollback transacional e persiste seus usuários de fixture;
    // deixá-la ao final evita contaminar os testes seguintes com o índice único de CPF do PostgreSQL.
    @Test @Transactional(propagation=Propagation.NOT_SUPPORTED)
    void publicacoesConcorrentesNaoDuplicamVinculoNemAuditoria() throws Exception {
        try (var executor=Executors.newFixedThreadPool(2)) {
            var inicio=new CountDownLatch(1);
            Callable<Void> acao=() -> {inicio.await(); alterar(loja,produto,true).andExpect(status().isOk()); return null;};
            var a=executor.submit(acao); var b=executor.submit(acao); inicio.countDown();
            a.get(20,TimeUnit.SECONDS); b.get(20,TimeUnit.SECONDS);
        }
        assertThat(publicacoes.findAllByEmpresa_IdAndProduto_IdOrderByLoja_IdAsc(empresa.getId(),produto.getId())).hasSize(1);
        assertThat(auditoria.findByEmpresaIdAndProdutoIdOrderByDataHoraDescIdDesc(empresa.getId(),produto.getId())).hasSize(1);
    }

    private void atualizarProduto(int preco, boolean ativo) throws Exception {
        mvc.perform(put("/produtos/"+produto.getId()).header("Authorization",token).contentType(MediaType.APPLICATION_JSON)
                .content(json.writeValueAsBytes(Map.of("nome","Produto","unidadeMedida","UN","precoVenda",preco,"ativo",ativo))))
                .andExpect(status().isOk());
    }
    private org.springframework.test.web.servlet.ResultActions alterar(LojaVirtualEntity l,ProdutoEntity p,boolean publicar) throws Exception {
        var pedido = new HashMap<String, Object>(); pedido.put("publicado", publicar);
        return mvc.perform(put(base(l)+"/"+p.getId()+"/publicacao").header("Authorization",token).contentType(MediaType.APPLICATION_JSON)
                .content(json.writeValueAsBytes(pedido))).andExpect(status().isOk());
    }
    private String base(LojaVirtualEntity l) {return "/lojas-virtuais/"+l.getId()+"/produtos";}
    private PublicacaoProdutoLojaEntity vinculo(LojaVirtualEntity l) {
        return publicacoes.findByEmpresa_IdAndLoja_IdAndProduto_Id(empresa.getId(),l.getId(),produto.getId()).orElseThrow();
    }
    private EmpresaEntity empresa() {var e=new EmpresaEntity();e.setRazaoSocial("Empresa");e.setAtivo(true);e.getCadastro().setRegimeTributario(RegimeTributario.SIMPLES_NACIONAL);return empresas.saveAndFlush(e);}
    private LojaVirtualEntity loja(EmpresaEntity e) {var l=new LojaVirtualEntity();l.setEmpresa(e);l.setNome("Loja");return lojas.saveAndFlush(l);}
    private ProdutoEntity produto(EmpresaEntity e) {var p=new ProdutoEntity();p.setEmpresa(e);p.setNome("Produto");p.setDescricao("Descrição de teste");p.setImagemPath("fixture-image");p.setCategoria(categoriasPadrao.computeIfAbsent(e.getId(), id -> categorias.saveAndFlush(new CategoriaProdutoEntity(e,"Geral",true))));p.setUnidadeMedida("UN");p.setPrecoVenda(BigDecimal.TEN);p.setClassificacaoOnline(ClassificacaoOnline.PERMITIDO);p.setEstoqueAtual(new BigDecimal("2.500"));return produtos.saveAndFlush(p);}
}
