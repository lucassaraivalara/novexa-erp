package br.com.novexa.erp.controller;

import br.com.novexa.erp.entity.EmpresaEntity;
import br.com.novexa.erp.entity.PerfilUsuario;
import br.com.novexa.erp.entity.ProdutoEntity;
import br.com.novexa.erp.exception.FalhaArmazenamentoException;
import br.com.novexa.erp.repository.EmpresaRepository;
import br.com.novexa.erp.repository.ProdutoRepository;
import br.com.novexa.erp.service.JwtService;
import br.com.novexa.erp.storage.ArquivoStorageService;
import br.com.novexa.erp.support.AutenticacaoTeste;
import br.com.novexa.erp.support.ImagemWebpTeste;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.oracle.bmc.model.BmcException;
import jakarta.persistence.EntityManager;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledIfEnvironmentVariable;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.test.web.servlet.MockMvc;

import java.math.BigDecimal;
import java.net.URI;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.catchThrowable;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.multipart;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@EnabledIfEnvironmentVariable(named = "OCI_OBJECT_STORAGE_API_IT", matches = "true")
@SpringBootTest(properties = {
        "spring.datasource.url=jdbc:h2:mem:produto-imagem-oci-api;MODE=PostgreSQL;DB_CLOSE_DELAY=-1",
        "spring.datasource.username=sa",
        "spring.datasource.password=",
        "spring.datasource.driver-class-name=org.h2.Driver",
        "spring.jpa.hibernate.ddl-auto=create-drop",
        "spring.jpa.show-sql=false",
        "spring.flyway.enabled=false",
        "novexa.jwt.secret=01234567890123456789012345678901",
        "novexa.jwt.expiration-ms=60000",
        "novexa.api.public-base-url=https://api.test",
        "novexa.images.url-ttl-seconds=900"
})
@AutoConfigureMockMvc
class ProdutoImagemOciApiIntegrationTest {
    private static final String BUCKET_TESTE = "novexa-image-test-v80-20261127";
    private static final String NAMESPACE_TESTE = "gr5dyfbsky1p";
    private static final String REGIAO_TESTE = "sa-saopaulo-1";

    @Autowired private MockMvc mvc;
    @Autowired private ObjectMapper json;
    @Autowired private EmpresaRepository empresas;
    @Autowired private ProdutoRepository produtos;
    @Autowired private br.com.novexa.erp.repository.UsuarioRepository usuarios;
    @Autowired private JwtService jwtService;
    @Autowired private EntityManager entityManager;
    @Autowired private ArquivoStorageService storage;

    private EmpresaEntity empresa;
    private EmpresaEntity outraEmpresa;
    private ProdutoEntity produto;
    private ProdutoEntity produtoDeOutraEmpresa;
    private String jwt;
    private String jwtOutraEmpresa;

    @DynamicPropertySource
    static void configurarObjectStorage(DynamicPropertyRegistry properties) {
        properties.add("oci.region", () -> requiredExact("OCI_IMAGE_TEST_REGION", REGIAO_TESTE));
        properties.add("oci.namespace", () -> requiredExact("OCI_IMAGE_TEST_NAMESPACE", NAMESPACE_TESTE));
        properties.add("oci.bucket", () -> requiredExact("OCI_IMAGE_TEST_BUCKET", BUCKET_TESTE));
    }

    @BeforeEach
    void prepararDadosSinteticos() {
        empresa = empresa("Empresa API OCI", "11222333000181");
        outraEmpresa = empresa("Outra Empresa API OCI", "12345678000190");
        produto = produto(empresa, new BigDecimal("-4.000"));
        produtoDeOutraEmpresa = produto(outraEmpresa, BigDecimal.ZERO);
        jwt = AutenticacaoTeste.token(usuarios, jwtService, empresa, PerfilUsuario.USUARIO, "02360684663");
        jwtOutraEmpresa = AutenticacaoTeste.token(
                usuarios, jwtService, outraEmpresa, PerfilUsuario.USUARIO, "02360684664");
    }

    @Test
    void uploadAutenticadoPersisteExibeSubstituiEExcluiSemCruzarEmpresaOuAlterarEstoque() throws Exception {
        List<String> chavesCriadas = new ArrayList<>();
        byte[] bytesWebp = ImagemWebpTeste.bytes();
        try {
            var primeiroUpload = mvc.perform(multipart("/produtos/{id}/imagem", produto.getId())
                            .file(arquivo(bytesWebp)).header(HttpHeaders.AUTHORIZATION, jwt))
                    .andExpect(status().isOk())
                    .andReturn();
            String caminhoAnterior = json.readTree(primeiroUpload.getResponse().getContentAsString())
                    .get("imagemPath").asText();
            chavesCriadas.add(caminhoAnterior);
            assertThat(caminhoAnterior).startsWith(
                    "empresas/" + empresa.getId() + "/produtos/" + produto.getId() + "/");
            assertThat(storage.lerImagem(caminhoAnterior)).containsExactly(bytesWebp);

            entityManager.clear();
            assertThat(produtos.findById(produto.getId()).orElseThrow().getImagemPath()).isEqualTo(caminhoAnterior);
            var reaberto = mvc.perform(get("/produtos/{id}", produto.getId())
                            .header(HttpHeaders.AUTHORIZATION, jwt))
                    .andExpect(status().isOk())
                    .andReturn();
            var produtoReaberto = json.readTree(reaberto.getResponse().getContentAsString());
            assertThat(produtoReaberto.get("imagemPath").asText()).isEqualTo(caminhoAnterior);
            assertThat(produtoReaberto.get("estoqueAtual").decimalValue()).isEqualByComparingTo("-4.000");
            String urlImagem = produtoReaberto.get("imagemUrl").asText();
            URI uriImagem = URI.create(urlImagem);
            String[] parametros = uriImagem.getRawQuery().split("&");
            long expiraEm = Long.parseLong(parametros[0].substring("expires=".length()));
            String assinatura = parametros[1].substring("signature=".length());
            assertThat(expiraEm - Instant.now().getEpochSecond()).isBetween(850L, 900L);

            var imagemRecuperada = mvc.perform(get(uriImagem.getRawPath())
                            .param("expires", Long.toString(expiraEm)).param("signature", assinatura))
                    .andExpect(status().isOk())
                    .andExpect(org.springframework.test.web.servlet.result.MockMvcResultMatchers
                            .content().contentType("image/webp"))
                    .andReturn();
            assertThat(imagemRecuperada.getResponse().getContentAsByteArray()).containsExactly(bytesWebp);
            assertThat(imagemRecuperada.getResponse().getHeader(HttpHeaders.CACHE_CONTROL))
                    .contains("private", "max-age=300");

            mvc.perform(get("/imagens/produtos/{empresaId}/{produtoId}", outraEmpresa.getId(),
                            produtoDeOutraEmpresa.getId())
                            .param("expires", Long.toString(expiraEm)).param("signature", assinatura))
                    .andExpect(status().isNotFound());
            mvc.perform(get("/produtos/{id}", produto.getId())
                            .header(HttpHeaders.AUTHORIZATION, jwtOutraEmpresa))
                    .andExpect(status().isNotFound());
            mvc.perform(multipart("/produtos/{id}/imagem", produto.getId())
                            .file(arquivo(bytesWebp)).header(HttpHeaders.AUTHORIZATION, jwtOutraEmpresa))
                    .andExpect(status().isNotFound());

            var substituicao = mvc.perform(multipart("/produtos/{id}/imagem", produto.getId())
                            .file(arquivo(bytesWebp)).header(HttpHeaders.AUTHORIZATION, jwt))
                    .andExpect(status().isOk())
                    .andReturn();
            String caminhoAtual = json.readTree(substituicao.getResponse().getContentAsString())
                    .get("imagemPath").asText();
            chavesCriadas.add(caminhoAtual);
            assertThat(caminhoAtual).isNotEqualTo(caminhoAnterior);
            assertImagemAusente(caminhoAnterior);
            assertThat(storage.lerImagem(caminhoAtual)).containsExactly(bytesWebp);

            entityManager.clear();
            assertThat(produtos.findById(produto.getId()).orElseThrow().getImagemPath()).isEqualTo(caminhoAtual);
            var urlAtualizada = mvc.perform(get("/produtos/{id}", produto.getId())
                            .header(HttpHeaders.AUTHORIZATION, jwt))
                    .andExpect(status().isOk())
                    .andReturn();
            String novaUrl = json.readTree(urlAtualizada.getResponse().getContentAsString())
                    .get("imagemUrl").asText();
            assertThat(novaUrl).isNotEqualTo(urlImagem);

            mvc.perform(delete("/produtos/{id}/imagem", produto.getId())
                            .header(HttpHeaders.AUTHORIZATION, jwt))
                    .andExpect(status().isOk());
            entityManager.clear();
            assertThat(produtos.findById(produto.getId()).orElseThrow().getImagemPath()).isNull();
            assertImagemAusente(caminhoAtual);
            assertThat(produtos.findById(produto.getId()).orElseThrow().getEstoqueAtual())
                    .isEqualByComparingTo("-4.000");
        } finally {
            for (String chave : chavesCriadas) {
                storage.removerImagem(chave, empresa.getId(), produto.getId());
            }
        }
    }

    private MockMultipartFile arquivo(byte[] bytes) {
        return new MockMultipartFile("arquivo", "foto.webp", "image/webp", bytes);
    }

    private void assertImagemAusente(String chave) {
        Throwable erro = catchThrowable(() -> storage.lerImagem(chave));
        assertThat(erro).isInstanceOf(FalhaArmazenamentoException.class);
        assertThat(erro.getCause()).isInstanceOf(BmcException.class);
        assertThat(((BmcException) erro.getCause()).getStatusCode()).isEqualTo(404);
    }

    private EmpresaEntity empresa(String nome, String cnpj) {
        EmpresaEntity nova = new EmpresaEntity();
        nova.setRazaoSocial(nome);
        nova.setCnpj(cnpj);
        nova.setAtivo(true);
        return empresas.saveAndFlush(nova);
    }

    private ProdutoEntity produto(EmpresaEntity dona, BigDecimal estoque) {
        ProdutoEntity novo = new ProdutoEntity();
        novo.setEmpresa(dona);
        novo.setNome("Produto sintético de qualificação OCI");
        novo.setCodigoInterno("TEST-OCI-" + dona.getId());
        novo.setUnidadeMedida("UN");
        novo.setPrecoVenda(new BigDecimal("19.90"));
        novo.setEstoqueAtual(estoque);
        return produtos.saveAndFlush(novo);
    }

    private static String required(String nome) {
        String valor = System.getenv(nome);
        if (valor == null || valor.isBlank()) throw new IllegalStateException("Informe " + nome + ".");
        return valor;
    }

    private static String requiredExact(String nome, String esperado) {
        String valor = required(nome);
        if (!esperado.equals(valor)) {
            throw new IllegalStateException(nome + " deve apontar ao destino OCI isolado aprovado.");
        }
        return valor;
    }
}
