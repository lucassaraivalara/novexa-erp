package br.com.novexa.erp.controller;

import br.com.novexa.erp.entity.EmpresaEntity;
import br.com.novexa.erp.entity.PerfilUsuario;
import br.com.novexa.erp.entity.ProdutoEntity;
import br.com.novexa.erp.entity.PublicacaoProdutoLojaEntity;
import br.com.novexa.erp.entity.RegimeTributario;
import br.com.novexa.erp.entity.TipoIntegracaoLoja;
import br.com.novexa.erp.repository.EmpresaRepository;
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
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;
import jakarta.persistence.EntityManager;

import java.math.BigDecimal;
import java.util.Map;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest(properties = {
        "spring.datasource.url=jdbc:h2:mem:loja-virtual-admin;MODE=PostgreSQL;DB_CLOSE_DELAY=-1",
        "spring.datasource.username=sa",
        "spring.datasource.password=",
        "spring.datasource.driver-class-name=org.h2.Driver",
        "spring.jpa.hibernate.ddl-auto=create-drop",
        "spring.flyway.enabled=false",
        "novexa.jwt.secret=01234567890123456789012345678901",
        "novexa.jwt.expiration-ms=60000"
})
@AutoConfigureMockMvc
@Transactional
class LojaVirtualHttpTest {
    @Autowired private MockMvc mvc;
    @Autowired private ObjectMapper json;
    @Autowired private EmpresaRepository empresas;
    @Autowired private UsuarioRepository usuarios;
    @Autowired private LojaVirtualRepository lojas;
    @Autowired private ProdutoRepository produtos;
    @Autowired private PublicacaoProdutoLojaRepository publicacoes;
    @Autowired private JwtService jwt;
    @Autowired private EntityManager entityManager;

    private EmpresaEntity empresaA;
    private EmpresaEntity empresaB;
    private String tokenA;
    private String tokenB;

    @BeforeEach
    void preparar() {
        empresaA = empresa("Empresa A");
        empresaB = empresa("Empresa B");
        tokenA = token(empresaA, "12345678909", PerfilUsuario.ADMIN);
        tokenB = token(empresaB, "52998224725", PerfilUsuario.OPERADOR);
    }

    @Test
    void criaListaConsultaAtualizaEAlteraSituacaoSemExcluirPublicacao() throws Exception {
        UUID publicIdForjado = UUID.randomUUID();
        long id = criar(tokenA, Map.of(
                "nome", " Loja A ",
                "empresaId", empresaB.getId(),
                "publicId", publicIdForjado.toString(),
                "tipoIntegracao", "SITE_LOJA"
        ));

        entityManager.flush();
        entityManager.clear();
        var criada = lojas.findById(id).orElseThrow();
        assertThat(criada.getEmpresa().getId()).isEqualTo(empresaA.getId());
        assertThat(criada.getPublicId()).isNotEqualTo(publicIdForjado);
        assertThat(criada.getPublicId().version()).isEqualTo(4);
        assertThat(criada.getTipoIntegracao()).isEqualTo(TipoIntegracaoLoja.SITE_LOJA);

        mvc.perform(get("/lojas-virtuais").header(HttpHeaders.AUTHORIZATION, tokenA)
                        .param("page", "0").param("size", "1").param("sort", "nome,asc"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalItems").value(1))
                .andExpect(jsonPath("$.items[0].id").value(id))
                .andExpect(jsonPath("$.items[0].tipoIntegracao").value("SITE_LOJA"));
        mvc.perform(get("/lojas-virtuais/" + id).header(HttpHeaders.AUTHORIZATION, tokenA))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.nome").value("Loja A"))
                .andExpect(jsonPath("$.publicId").value(criada.getPublicId().toString()));

        mvc.perform(put("/lojas-virtuais/" + id).header(HttpHeaders.AUTHORIZATION, tokenA)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json.writeValueAsBytes(Map.of("nome", " Loja Atualizada ", "publicId", publicIdForjado.toString()))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.nome").value("Loja Atualizada"))
                .andExpect(jsonPath("$.publicId").value(criada.getPublicId().toString()));

        var produto = produto(empresaA);
        var publicacao = new PublicacaoProdutoLojaEntity();
        publicacao.setEmpresa(empresaA);
        publicacao.setLoja(criada);
        publicacao.setProduto(produto);
        publicacao.setPublicado(true);
        publicacoes.saveAndFlush(publicacao);

        mvc.perform(patch("/lojas-virtuais/" + id + "/situacao").header(HttpHeaders.AUTHORIZATION, tokenA)
                        .contentType(MediaType.APPLICATION_JSON).content("{\"ativo\":false}"))
                .andExpect(status().isOk()).andExpect(jsonPath("$.ativo").value(false));
        entityManager.flush();
        entityManager.clear();
        assertThat(lojas.findById(id).orElseThrow().isAtivo()).isFalse();
        assertThat(publicacoes.findByEmpresa_IdAndLoja_IdAndProduto_Id(
                empresaA.getId(), id, produto.getId()
        )).get().extracting(PublicacaoProdutoLojaEntity::isPublicado).isEqualTo(true);

        mvc.perform(patch("/lojas-virtuais/" + id + "/situacao").header(HttpHeaders.AUTHORIZATION, tokenA)
                        .contentType(MediaType.APPLICATION_JSON).content("{\"ativo\":true}"))
                .andExpect(status().isOk()).andExpect(jsonPath("$.ativo").value(true));
    }

    @Test
    void isolaLeituraEdicaoSituacaoEColecoesPorEmpresa() throws Exception {
        long idB = criar(tokenB, Map.of("nome", "Loja privada B"));
        long idA = criar(tokenA, Map.of("nome", "Loja A"));

        mvc.perform(get("/lojas-virtuais").header(HttpHeaders.AUTHORIZATION, tokenA))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalItems").value(1))
                .andExpect(jsonPath("$.items[0].id").value(idA));
        mvc.perform(get("/lojas-virtuais/" + idB).header(HttpHeaders.AUTHORIZATION, tokenA))
                .andExpect(status().isNotFound());
        mvc.perform(put("/lojas-virtuais/" + idB).header(HttpHeaders.AUTHORIZATION, tokenA)
                        .contentType(MediaType.APPLICATION_JSON).content("{\"nome\":\"Forjada\"}"))
                .andExpect(status().isNotFound());
        mvc.perform(patch("/lojas-virtuais/" + idB + "/situacao").header(HttpHeaders.AUTHORIZATION, tokenA)
                        .contentType(MediaType.APPLICATION_JSON).content("{\"ativo\":false}"))
                .andExpect(status().isNotFound());

        entityManager.flush();
        entityManager.clear();
        assertThat(lojas.findById(idB).orElseThrow().getNome()).isEqualTo("Loja privada B");
        assertThat(lojas.findById(idB).orElseThrow().isAtivo()).isTrue();
    }

    @Test
    void rejeitaTipoNaoSuportadoDadosInvalidosERequisicoesSemAutenticacao() throws Exception {
        mvc.perform(post("/lojas-virtuais").header(HttpHeaders.AUTHORIZATION, tokenA)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"nome\":\"Loja externa\",\"tipoIntegracao\":\"SHOPIFY\"}"))
                .andExpect(status().isBadRequest());
        mvc.perform(post("/lojas-virtuais").header(HttpHeaders.AUTHORIZATION, tokenA)
                        .contentType(MediaType.APPLICATION_JSON).content("{\"nome\":\"   \"}"))
                .andExpect(status().isBadRequest());
        mvc.perform(get("/lojas-virtuais")).andExpect(status().isUnauthorized());
        mvc.perform(post("/lojas-virtuais").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"nome\":\"Sem sessão\"}"))
                .andExpect(status().isUnauthorized());
    }

    private long criar(String token, Map<String, Object> dados) throws Exception {
        var resultado = mvc.perform(post("/lojas-virtuais").header(HttpHeaders.AUTHORIZATION, token)
                        .contentType(MediaType.APPLICATION_JSON).content(json.writeValueAsBytes(dados)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.ativo").value(true))
                .andReturn();
        return json.readTree(resultado.getResponse().getContentAsString()).get("id").asLong();
    }

    private ProdutoEntity produto(EmpresaEntity empresa) {
        var produto = new ProdutoEntity();
        produto.setEmpresa(empresa);
        produto.setCodigoInterno("LOJA-HTTP-1");
        produto.setNome("Produto de teste");
        produto.setUnidadeMedida("UN");
        produto.setPrecoCusto(new BigDecimal("8.00"));
        produto.setPrecoVenda(new BigDecimal("12.00"));
        produto.setEstoqueAtual(new BigDecimal("25.000"));
        produto.setEstoqueMinimo(BigDecimal.ZERO);
        produto.setControlaEstoque(true);
        produto.setAtivo(true);
        return produtos.saveAndFlush(produto);
    }

    private EmpresaEntity empresa(String nome) {
        var empresa = new EmpresaEntity();
        empresa.setRazaoSocial(nome);
        empresa.setAtivo(true);
        empresa.getCadastro().setRegimeTributario(RegimeTributario.SIMPLES_NACIONAL);
        return empresas.saveAndFlush(empresa);
    }

    private String token(EmpresaEntity empresa, String cpf, PerfilUsuario perfil) {
        return br.com.novexa.erp.support.AutenticacaoTeste.token(usuarios, jwt, empresa, perfil, cpf);
    }
}
