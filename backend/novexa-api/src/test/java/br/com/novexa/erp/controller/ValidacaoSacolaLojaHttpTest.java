package br.com.novexa.erp.controller;

import br.com.novexa.erp.entity.EmpresaEntity;
import br.com.novexa.erp.entity.ClassificacaoOnline;
import br.com.novexa.erp.entity.CategoriaProdutoEntity;
import br.com.novexa.erp.entity.LojaVirtualEntity;
import br.com.novexa.erp.entity.ProdutoEntity;
import br.com.novexa.erp.entity.PublicacaoProdutoLojaEntity;
import br.com.novexa.erp.entity.RegimeTributario;
import br.com.novexa.erp.repository.EmpresaRepository;
import br.com.novexa.erp.repository.CategoriaProdutoRepository;
import br.com.novexa.erp.repository.LojaVirtualRepository;
import br.com.novexa.erp.repository.ProdutoRepository;
import br.com.novexa.erp.repository.PublicacaoProdutoLojaRepository;
import br.com.novexa.erp.repository.UsuarioRepository;
import br.com.novexa.erp.service.JwtService;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;

@SpringBootTest(properties={"spring.datasource.url=${NOVEXA_TEST_DB_URL:jdbc:h2:mem:validacao-sacola;MODE=PostgreSQL;DB_CLOSE_DELAY=-1}",
        "spring.datasource.username=${NOVEXA_TEST_DB_USER:sa}", "spring.datasource.password=${NOVEXA_TEST_DB_PASSWORD:}",
        "spring.datasource.driver-class-name=${NOVEXA_TEST_DB_DRIVER:org.h2.Driver}",
        "spring.jpa.hibernate.ddl-auto=${NOVEXA_TEST_DDL_AUTO:create-drop}",
        "spring.flyway.enabled=${NOVEXA_TEST_FLYWAY_ENABLED:false}",
        "novexa.jwt.secret=01234567890123456789012345678901", "novexa.jwt.expiration-ms=60000"})
@AutoConfigureMockMvc
@Transactional
class ValidacaoSacolaLojaHttpTest {
    @Autowired MockMvc mvc;
    @Autowired ObjectMapper json;
    @Autowired EmpresaRepository empresas;
    @Autowired CategoriaProdutoRepository categorias;
    @Autowired LojaVirtualRepository lojas;
    @Autowired ProdutoRepository produtos;
    @Autowired PublicacaoProdutoLojaRepository publicacoes;

    private EmpresaEntity empresa;
    private LojaVirtualEntity loja;
    private ProdutoEntity produto;
    private PublicacaoProdutoLojaEntity publicacao;

    @BeforeEach
    void preparar() {
        empresa = new EmpresaEntity();
        empresa.setRazaoSocial("Empresa validação");
        empresa.setAtivo(true);
        empresa.setControlaEstoque(true);
        empresa.getCadastro().setRegimeTributario(RegimeTributario.SIMPLES_NACIONAL);
        empresa = empresas.saveAndFlush(empresa);

        loja = new LojaVirtualEntity();
        loja.setEmpresa(empresa);
        loja.setNome("Loja");
        loja = lojas.saveAndFlush(loja);

        produto = new ProdutoEntity();
        produto.setEmpresa(empresa);
        produto.setNome("Produto");
        produto.setAtivo(true);
        produto.setUnidadeMedida("UN");
        produto.setControlaEstoque(true);
        produto.setPrecoVenda(new BigDecimal("10.00"));
        produto.setClassificacaoOnline(ClassificacaoOnline.PERMITIDO);
        produto.setEstoqueAtual(new BigDecimal("2.500"));
        produto = produtos.saveAndFlush(produto);

        publicacao = new PublicacaoProdutoLojaEntity();
        publicacao.setEmpresa(empresa);
        publicacao.setLoja(loja);
        publicacao.setProduto(produto);
        publicacao.setPublicado(true);
        publicacao = publicacoes.saveAndFlush(publicacao);
    }

    @Test
    void validaSemJwtUsaDadosAtuaisERepetirNaoAlteraEstoque() throws Exception {
        var payload = pedido(publicacao.getProductRef(), 2, "10.00");
        String caminho = caminho(loja);

        for (int tentativa = 0; tentativa < 2; tentativa++) {
            mvc.perform(post(caminho).contentType(MediaType.APPLICATION_JSON).content(payload))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.podeProsseguir").value(true))
                    .andExpect(jsonPath("$.itens[0].productRef").value(publicacao.getProductRef()))
                    .andExpect(jsonPath("$.itens[0].precoAtual").value(10.00))
                    .andExpect(jsonPath("$.itens[0].quantidadeMaxima").value(2))
                    .andExpect(jsonPath("$.itens[0].disponibilidade").value("AVAILABLE"))
                    .andExpect(jsonPath("$.itens[0].elegibilidadeOnline").value("APPROVED"))
                    .andExpect(jsonPath("$.itens[0].motivoElegibilidade").value("SEM_RESTRICAO_ESPECIFICA"))
                    .andExpect(jsonPath("$.itens[0].produtoId").doesNotExist())
                    .andExpect(jsonPath("$.itens[0].empresaId").doesNotExist())
                    .andExpect(jsonPath("$.itens[0].precoCusto").doesNotExist())
                    .andExpect(header().string("Cache-Control", "no-store"));
        }

        assertThat(produtos.findById(produto.getId()).orElseThrow().getEstoqueAtual())
                .isEqualByComparingTo("2.500");
        assertThat(publicacoes.findById(publicacao.getId()).orElseThrow().isPublicado()).isTrue();
    }

    @Test
    void produtoComumPublicadoPermiteValidacaoSemReclassificarProdutoAutomatico() throws Exception {
        produto.setClassificacaoOnline(ClassificacaoOnline.AUTOMATICA);
        produtos.saveAndFlush(produto);

        mvc.perform(post(caminho(loja)).contentType(MediaType.APPLICATION_JSON)
                        .content(pedido(publicacao.getProductRef(), 1, "10.00")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.podeProsseguir").value(true))
                .andExpect(jsonPath("$.itens[0].elegibilidadeOnline").value("APPROVED"))
                .andExpect(jsonPath("$.itens[0].motivoElegibilidade").value("SEM_RESTRICAO_ESPECIFICA"))
                .andExpect(jsonPath("$.itens[0].divergencias").isEmpty());

        assertThat(publicacoes.findById(publicacao.getId()).orElseThrow().isPublicado()).isTrue();
        assertThat(produtos.findById(produto.getId()).orElseThrow().getEstoqueAtual())
                .isEqualByComparingTo("2.500");
        assertThat(produtos.findById(produto.getId()).orElseThrow().getClassificacaoOnline())
                .isEqualTo(ClassificacaoOnline.AUTOMATICA);
    }

    @Test
    void bloqueiaPrecoAlteradoEDevolvePrecoAtualDoErp() throws Exception {
        mvc.perform(get("/v1/public/lojas/" + loja.getPublicId() + "/catalogo"))
                .andExpect(status().isOk()).andExpect(jsonPath("$.produtos[0].preco").value(10.00));
        produto.setPrecoVenda(new BigDecimal("12.00"));
        produtos.saveAndFlush(produto);

        mvc.perform(post(caminho(loja)).contentType(MediaType.APPLICATION_JSON)
                        .content(pedido(publicacao.getProductRef(), 1, "10.00")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.podeProsseguir").value(false))
                .andExpect(jsonPath("$.itens[0].precoAlterado").value(true))
                .andExpect(jsonPath("$.itens[0].precoAtual").value(12.00))
                .andExpect(jsonPath("$.itens[0].divergencias[0]").value("PRECO_ALTERADO"));

        mvc.perform(post(caminho(loja)).contentType(MediaType.APPLICATION_JSON)
                        .content(pedido(publicacao.getProductRef(), 1, "12.00")))
                .andExpect(status().isOk()).andExpect(jsonPath("$.podeProsseguir").value(true));
    }

    @Test
    void bloqueiaDespublicadoSemExporProdutoDeOutraLojaOuInexistente() throws Exception {
        publicacao.setPublicado(false);
        publicacoes.saveAndFlush(publicacao);
        mvc.perform(post(caminho(loja)).contentType(MediaType.APPLICATION_JSON)
                        .content(pedido(publicacao.getProductRef(), 1, "10.00")))
                .andExpect(status().isOk()).andExpect(jsonPath("$.podeProsseguir").value(false))
                .andExpect(jsonPath("$.itens[0].divergencias[0]").value("PRODUTO_NAO_PUBLICADO"))
                .andExpect(jsonPath("$.itens[0].precoAtual").doesNotExist());

        LojaVirtualEntity outra = new LojaVirtualEntity();
        outra.setEmpresa(empresa);
        outra.setNome("Outra");
        outra = lojas.saveAndFlush(outra);
        var linkOutro = new PublicacaoProdutoLojaEntity();
        linkOutro.setEmpresa(empresa);
        linkOutro.setLoja(outra);
        linkOutro.setProduto(produto);
        linkOutro.setPublicado(true);
        linkOutro = publicacoes.saveAndFlush(linkOutro);
        for (String ref : List.of(linkOutro.getProductRef(), UUID.randomUUID().toString())) {
            mvc.perform(post(caminho(loja)).contentType(MediaType.APPLICATION_JSON)
                            .content(pedido(ref, 1, "10.00")))
                    .andExpect(status().isOk()).andExpect(jsonPath("$.podeProsseguir").value(false))
                    .andExpect(jsonPath("$.itens[0].divergencias[0]").value("PRODUTO_NAO_ENCONTRADO"))
                    .andExpect(jsonPath("$.itens[0].produtoId").doesNotExist());
        }
    }

    @Test
    void isolamentoPublicoEntreEmpresasELojasEPermissoesAnonimasExatas() throws Exception {
        EmpresaEntity outraEmpresa = new EmpresaEntity();
        outraEmpresa.setRazaoSocial("Outra empresa");
        outraEmpresa.setAtivo(true);
        outraEmpresa.getCadastro().setRegimeTributario(RegimeTributario.SIMPLES_NACIONAL);
        outraEmpresa = empresas.saveAndFlush(outraEmpresa);
        LojaVirtualEntity outraLoja = new LojaVirtualEntity();
        outraLoja.setEmpresa(outraEmpresa);
        outraLoja.setNome("Loja externa");
        outraLoja = lojas.saveAndFlush(outraLoja);
        ProdutoEntity outroProduto = new ProdutoEntity();
        outroProduto.setEmpresa(outraEmpresa);
        outroProduto.setNome("Produto externo");
        outroProduto.setAtivo(true);
        outroProduto.setUnidadeMedida("UN");
        outroProduto.setPrecoVenda(BigDecimal.TEN);
        outroProduto.setEstoqueAtual(BigDecimal.TEN);
        outroProduto = produtos.saveAndFlush(outroProduto);
        PublicacaoProdutoLojaEntity outroVinculo = new PublicacaoProdutoLojaEntity();
        outroVinculo.setEmpresa(outraEmpresa);
        outroVinculo.setLoja(outraLoja);
        outroVinculo.setProduto(outroProduto);
        outroVinculo.setPublicado(true);
        outroVinculo = publicacoes.saveAndFlush(outroVinculo);

        mvc.perform(get("/v1/public/lojas/" + loja.getPublicId() + "/catalogo"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.produtos.length()").value(1))
                .andExpect(jsonPath("$.produtos[0].productRef").value(publicacao.getProductRef()))
                .andExpect(jsonPath("$.produtos[0].produtoId").doesNotExist())
                .andExpect(jsonPath("$.produtos[0].empresaId").doesNotExist());
        var exposta = publicacoes.findById(publicacao.getId()).orElseThrow();
        assertThat(exposta.getProductRefExpostoEm()).isNotNull();
        assertThatThrownBy(() -> exposta.atribuirProductRefLegadoConfirmado(UUID.randomUUID().toString(), true))
                .isInstanceOf(IllegalStateException.class);
        mvc.perform(post(caminho(loja)).contentType(MediaType.APPLICATION_JSON)
                        .content(pedido(outroVinculo.getProductRef(), 1, "10.00")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.podeProsseguir").value(false))
                .andExpect(jsonPath("$.itens[0].divergencias[0]").value("PRODUTO_NAO_ENCONTRADO"));

        mvc.perform(get("/v1/public/lojas/" + loja.getPublicId() + "/outra-rota"))
                .andExpect(status().isUnauthorized());
        mvc.perform(get("/lojas-virtuais/" + loja.getId() + "/produtos"))
                .andExpect(status().isUnauthorized());
        mvc.perform(post("/lojas-virtuais/" + loja.getId() + "/produtos/" + produto.getId() + "/publicacao")
                        .contentType(MediaType.APPLICATION_JSON).content("{\"publicado\":true}"))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void elegibilidadeDaSacolaPermaneceIndependenteDaUnidadeERevalidaAtividade() throws Exception {
        produto.setUnidadeMedida("KG");
        produtos.saveAndFlush(produto);
        mvc.perform(post(caminho(loja)).contentType(MediaType.APPLICATION_JSON)
                        .content(pedido(publicacao.getProductRef(), 1, "10.00")))
                .andExpect(status().isOk()).andExpect(jsonPath("$.podeProsseguir").value(true));

        produto.setAtivo(false);
        produtos.saveAndFlush(produto);
        mvc.perform(post(caminho(loja)).contentType(MediaType.APPLICATION_JSON)
                        .content(pedido(publicacao.getProductRef(), 1, "10.00")))
                .andExpect(status().isOk()).andExpect(jsonPath("$.podeProsseguir").value(false))
                .andExpect(jsonPath("$.itens[0].divergencias[0]").value("PRODUTO_INATIVO"));
    }

    @Test
    void bloqueiaProdutoRestritoNaSacolaMasAceitaAcessorioPermitido() throws Exception {
        produto.setCategoria(categorias.saveAndFlush(new CategoriaProdutoEntity(empresa, "Fumígenos", true)));
        produto.setNome("Tabaco Hakkah 20g");
        produto.setClassificacaoOnline(ClassificacaoOnline.RESTRITO);
        produtos.saveAndFlush(produto);

        mvc.perform(post(caminho(loja)).contentType(MediaType.APPLICATION_JSON)
                        .content(pedido(publicacao.getProductRef(), 1, "10.00")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.podeProsseguir").value(false))
                .andExpect(jsonPath("$.itens[0].valido").value(false))
                .andExpect(jsonPath("$.itens[0].divergencias[0]").value("PRODUTO_RESTRITO"));

        produto.setNome("Piteira de metal");
        produto.setClassificacaoOnline(ClassificacaoOnline.PERMITIDO);
        produtos.saveAndFlush(produto);
        mvc.perform(post(caminho(loja)).contentType(MediaType.APPLICATION_JSON)
                        .content(pedido(publicacao.getProductRef(), 1, "10.00")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.podeProsseguir").value(true));
    }

    @Test
    void sacolaReutilizaBloqueioPorNcmRegulatorio() throws Exception {
        produto.setNcm("85434000");
        produtos.saveAndFlush(produto);

        mvc.perform(post(caminho(loja)).contentType(MediaType.APPLICATION_JSON)
                        .content(pedido(publicacao.getProductRef(), 1, "10.00")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.podeProsseguir").value(false))
                .andExpect(jsonPath("$.itens[0].divergencias[0]").value("PRODUTO_RESTRITO"));
    }

    @Test
    void aplicaEstoqueControladoEIgnoraSaldoQuandoControleEfetivoDesligado() throws Exception {
        mvc.perform(post(caminho(loja)).contentType(MediaType.APPLICATION_JSON)
                        .content(pedido(publicacao.getProductRef(), 3, "10.00")))
                .andExpect(status().isOk()).andExpect(jsonPath("$.podeProsseguir").value(false))
                .andExpect(jsonPath("$.itens[0].quantidadeMaxima").value(2))
                .andExpect(jsonPath("$.itens[0].divergencias[0]").value("QUANTIDADE_INDISPONIVEL"));

        empresa.setControlaEstoque(false);
        empresas.saveAndFlush(empresa);
        mvc.perform(post(caminho(loja)).contentType(MediaType.APPLICATION_JSON)
                        .content(pedido(publicacao.getProductRef(), 50, "10.00")))
                .andExpect(status().isOk()).andExpect(jsonPath("$.podeProsseguir").value(true))
                .andExpect(jsonPath("$.itens[0].disponibilidade").value("UNCONTROLLED"))
                .andExpect(jsonPath("$.itens[0].quantidadeMaxima").doesNotExist());

        produto.setEstoqueAtual(BigDecimal.ZERO);
        produto.setControlaEstoque(true);
        empresa.setControlaEstoque(true);
        empresas.saveAndFlush(empresa);
        produtos.saveAndFlush(produto);
        mvc.perform(post(caminho(loja)).contentType(MediaType.APPLICATION_JSON)
                        .content(pedido(publicacao.getProductRef(), 1, "10.00")))
                .andExpect(status().isOk()).andExpect(jsonPath("$.podeProsseguir").value(false))
                .andExpect(jsonPath("$.itens[0].disponibilidade").value("SOLD_OUT"))
                .andExpect(jsonPath("$.itens[0].quantidadeMaxima").value(0));
    }

    @Test
    void rejeitaQuantidadeInvalidaDuplicidadeLojaAusenteEJsonInvalido() throws Exception {
        mvc.perform(post(caminho(loja)).contentType(MediaType.APPLICATION_JSON)
                        .content(pedido(publicacao.getProductRef(), 0, "10.00")))
                .andExpect(status().isBadRequest());
        mvc.perform(post(caminho(loja)).contentType(MediaType.APPLICATION_JSON)
                        .content("{\"itens\":[{\"productRef\":\"" + publicacao.getProductRef()
                                + "\",\"quantidade\":1.5,\"precoCatalogo\":10.00}]}"))
                .andExpect(status().isBadRequest());
        mvc.perform(post(caminho(loja)).contentType(MediaType.APPLICATION_JSON)
                        .content("{\"itens\":[{\"productRef\":\"" + publicacao.getProductRef()
                                + "\",\"produtoId\":1,\"quantidade\":1,\"precoCatalogo\":10.00}]}"))
                .andExpect(status().isBadRequest());
        mvc.perform(post(caminho(loja)).contentType(MediaType.APPLICATION_JSON)
                        .content("{\"itens\":[]}"))
                .andExpect(status().isBadRequest());
        List<Map<String, Object>> cemUmItens = java.util.stream.IntStream.range(0, 101)
                .mapToObj(i -> Map.<String, Object>of("productRef", UUID.randomUUID().toString(),
                        "quantidade", 1, "precoCatalogo", BigDecimal.TEN))
                .toList();
        mvc.perform(post(caminho(loja)).contentType(MediaType.APPLICATION_JSON)
                        .content(json.writeValueAsBytes(Map.of("itens", cemUmItens))))
                .andExpect(status().isBadRequest());
        String duplicados = "{\"itens\":[{\"productRef\":\"" + publicacao.getProductRef()
                + "\",\"quantidade\":1,\"precoCatalogo\":10.00},{\"productRef\":\""
                + publicacao.getProductRef() + "\",\"quantidade\":1,\"precoCatalogo\":10.00}]}";
        mvc.perform(post(caminho(loja)).contentType(MediaType.APPLICATION_JSON).content(duplicados))
                .andExpect(status().isBadRequest());
        mvc.perform(post(caminho(UUID.randomUUID())).contentType(MediaType.APPLICATION_JSON)
                        .content(pedido(publicacao.getProductRef(), 1, "10.00")))
                .andExpect(status().isNotFound());
        loja.setAtivo(false);
        lojas.saveAndFlush(loja);
        mvc.perform(post(caminho(loja)).contentType(MediaType.APPLICATION_JSON)
                        .content(pedido(publicacao.getProductRef(), 1, "10.00")))
                .andExpect(status().isNotFound());
        mvc.perform(post(caminho(loja)).contentType(MediaType.APPLICATION_JSON).content("not-json"))
                .andExpect(status().isBadRequest());
    }

    private String pedido(String productRef, int quantidade, String precoCatalogo) throws Exception {
        return json.writeValueAsString(Map.of("itens", List.of(Map.of("productRef", productRef,
                "quantidade", quantidade, "precoCatalogo", new BigDecimal(precoCatalogo)))));
    }

    private String caminho(LojaVirtualEntity destino) {
        return caminho(destino.getPublicId());
    }

    private String caminho(UUID publicId) {
        return "/v1/public/lojas/" + publicId + "/validacao-sacola";
    }
}
