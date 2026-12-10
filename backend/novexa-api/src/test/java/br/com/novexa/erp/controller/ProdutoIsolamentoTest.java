package br.com.novexa.erp.controller;

import br.com.novexa.erp.entity.EmpresaEntity;
import br.com.novexa.erp.entity.PerfilUsuario;
import br.com.novexa.erp.entity.ProdutoEntity;
import br.com.novexa.erp.repository.EmpresaRepository;
import br.com.novexa.erp.repository.ProdutoRepository;
import br.com.novexa.erp.service.JwtService;
import com.fasterxml.jackson.databind.ObjectMapper;
import jakarta.persistence.EntityManager;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpMethod;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import br.com.novexa.erp.storage.ArquivoStorageService;
import org.springframework.mock.web.MockMultipartFile;
import br.com.novexa.erp.storage.ProdutoImagemLinkSigner;
import br.com.novexa.erp.support.ImagemWebpTeste;

import java.math.BigDecimal;
import java.util.HashMap;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

// Exercita o filtro JWT, controller, service e consultas reais com duas empresas em banco isolado.
@SpringBootTest(properties = {
        "spring.datasource.url=jdbc:h2:mem:produto-isolamento;MODE=PostgreSQL;DB_CLOSE_DELAY=-1",
        "spring.datasource.username=sa",
        "spring.datasource.password=",
        "spring.datasource.driver-class-name=org.h2.Driver",
        "spring.jpa.hibernate.ddl-auto=create-drop",
        "spring.jpa.show-sql=false",
        "novexa.jwt.secret=01234567890123456789012345678901",
        "novexa.jwt.expiration-ms=60000"
})
@AutoConfigureMockMvc
@Transactional
class ProdutoIsolamentoTest {
    @Autowired br.com.novexa.erp.repository.UsuarioRepository usuarios;

    @Autowired private MockMvc mvc;
    @Autowired private ObjectMapper json;
    @Autowired private EmpresaRepository empresas;
    @Autowired private ProdutoRepository produtos;
    @Autowired private JwtService jwtService;
    @Autowired private EntityManager entityManager;
    @MockitoBean private ArquivoStorageService arquivoStorageService;
    @Autowired private ProdutoImagemLinkSigner imagemLinkSigner;

    private EmpresaEntity empresa1;
    private EmpresaEntity empresa2;
    private ProdutoEntity produto1;
    private ProdutoEntity produto2;
    private String authorization;

    @BeforeEach
    void preparar() {
        empresa1 = empresa("Empresa 1", "11222333000181");
        empresa2 = empresa("Empresa 2", "12345678000190");
        produto1 = produto(empresa1);
        produto2 = produto(empresa2);
        authorization = br.com.novexa.erp.support.AutenticacaoTeste.token(usuarios, jwtService, empresa1, PerfilUsuario.USUARIO, "02360684663");
    }

    @ParameterizedTest
    @ValueSource(booleans = {false, true})
    void listarSomenteProdutosDaEmpresaAutenticada(boolean informarOutraEmpresa) throws Exception {
        var request = get("/produtos").header(HttpHeaders.AUTHORIZATION, authorization);
        if (informarOutraEmpresa) request.param("empresaId", empresa2.getId().toString());

        mvc.perform(request).andExpect(status().isOk())
                .andExpect(jsonPath("$.items.length()").value(1))
                .andExpect(jsonPath("$.items[0].id").value(produto1.getId()))
                .andExpect(jsonPath("$.items[0].empresaId").value(empresa1.getId()));
    }

    @ParameterizedTest
    @ValueSource(booleans = {false, true})
    void cadastrarNaEmpresaAutenticadaMesmoComEmpresaForjadaNoBody(boolean informarOutraEmpresa) throws Exception {
        Map<String, Object> dados = dados();
        if (informarOutraEmpresa) dados.put("empresaId", empresa2.getId());

        var resultado = mvc.perform(post("/produtos").header(HttpHeaders.AUTHORIZATION, authorization)
                        .contentType(MediaType.APPLICATION_JSON).content(json.writeValueAsBytes(dados)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.empresaId").value(empresa1.getId()))
                .andReturn();

        Long id = json.readTree(resultado.getResponse().getContentAsString()).get("id").asLong();
        entityManager.flush();
        entityManager.clear();
        assertThat(produtos.findById(id).orElseThrow().getEmpresa().getId()).isEqualTo(empresa1.getId());
        assertThat(produtos.findAllByEmpresaIdOrderByNomeAsc(empresa2.getId())).hasSize(1);
    }

    @ParameterizedTest
    @ValueSource(strings = {"Produto", "SKU-001", "7891234567890"})
    void buscarPorTermoMantemEscopoDaEmpresaEmTodasAsConsultas(String termo) throws Exception {
        mvc.perform(get("/produtos/buscar").param("termo", termo)
                        .param("empresaId", empresa2.getId().toString())
                        .header(HttpHeaders.AUTHORIZATION, authorization))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1))
                .andExpect(jsonPath("$[0].id").value(produto1.getId()));
    }

    @ParameterizedTest
    @CsvSource({"GET,false", "GET,true", "PUT,false", "PUT,true", "DELETE,false", "DELETE,true"})
    void naoPermitirAcessoOuAlteracaoDeProdutoDaOutraEmpresa(String metodo, boolean informarOutraEmpresa) throws Exception {
        var request = request(HttpMethod.valueOf(metodo), "/produtos/" + produto2.getId())
                .header(HttpHeaders.AUTHORIZATION, authorization);
        Map<String, Object> dados = dados();
        if (informarOutraEmpresa) {
            request.param("empresaId", empresa2.getId().toString());
            dados.put("empresaId", empresa2.getId());
        }
        if (metodo.equals("PUT")) {
            request.contentType(MediaType.APPLICATION_JSON).content(json.writeValueAsBytes(dados));
        }

        mvc.perform(request).andExpect(status().isNotFound());

        entityManager.flush();
        entityManager.clear();
        ProdutoEntity preservado = produtos.findById(produto2.getId()).orElseThrow();
        assertThat(preservado.getNome()).isEqualTo("Produto de teste");
        assertThat(preservado.getAtivo()).isTrue();
        assertThat(preservado.getPrecoVenda()).isEqualByComparingTo("19.90");
        assertThat(preservado.getEmpresa().getId()).isEqualTo(empresa2.getId());
    }

    @ParameterizedTest
    @ValueSource(booleans = {false, true})
    void consultarAtualizarEInativarProdutoProprioSemTrocarEmpresa(boolean informarOutraEmpresa) throws Exception {
        String url = "/produtos/" + produto1.getId();
        mvc.perform(get(url).header(HttpHeaders.AUTHORIZATION, authorization))
                .andExpect(status().isOk()).andExpect(jsonPath("$.id").value(produto1.getId()));

        Map<String, Object> dados = dados();
        if (informarOutraEmpresa) dados.put("empresaId", empresa2.getId());
        mvc.perform(put(url).header(HttpHeaders.AUTHORIZATION, authorization)
                        .contentType(MediaType.APPLICATION_JSON).content(json.writeValueAsBytes(dados)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.nome").value("Produto alterado"))
                .andExpect(jsonPath("$.empresaId").value(empresa1.getId()));

        mvc.perform(delete(url).header(HttpHeaders.AUTHORIZATION, authorization))
                .andExpect(status().isNoContent());
        entityManager.flush();
        entityManager.clear();
        ProdutoEntity salvo = produtos.findById(produto1.getId()).orElseThrow();
        assertThat(salvo.getAtivo()).isFalse();
        assertThat(salvo.getNome()).isEqualTo("Produto alterado");
        assertThat(salvo.getEmpresa().getId()).isEqualTo(empresa1.getId());
    }

    @Test
    void uploadImagemPersisteReferenciaERecuperaImagemAoReabrir() throws Exception {
        String caminho = "empresas/" + empresa1.getId() + "/produtos/" + produto1.getId()
                + "/00000000-0000-0000-0000-000000000042.webp";
        org.mockito.Mockito.when(arquivoStorageService.salvarImagemProduto(
                org.mockito.ArgumentMatchers.eq(empresa1.getId()), org.mockito.ArgumentMatchers.eq(produto1.getId()),
                org.mockito.ArgumentMatchers.any())).thenReturn(caminho);
        org.mockito.Mockito.when(arquivoStorageService.obterUrlPublica(caminho, empresa1.getId(), produto1.getId()))
                .thenAnswer(inv -> imagemLinkSigner.url(caminho, empresa1.getId(), produto1.getId()));
        org.mockito.Mockito.when(arquivoStorageService.lerImagem(caminho)).thenReturn(ImagemWebpTeste.bytes());
        MockMultipartFile imagem = new MockMultipartFile("arquivo", "foto.webp", "image/webp", ImagemWebpTeste.bytes());

        mvc.perform(multipart("/produtos/{id}/imagem", produto1.getId()).file(imagem)
                        .header(HttpHeaders.AUTHORIZATION, authorization))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.imagemPath").value(caminho));

        entityManager.flush();
        entityManager.clear();
        assertThat(produtos.findById(produto1.getId()).orElseThrow().getImagemPath()).isEqualTo(caminho);
        var consulta = mvc.perform(get("/produtos/{id}", produto1.getId()).header(HttpHeaders.AUTHORIZATION, authorization))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.imagemPath").value(caminho))
                .andExpect(jsonPath("$.imagemUrl").value(org.hamcrest.Matchers.startsWith("https://api.test/imagens/produtos/")))
                .andReturn();
        String imagemUrl = json.readTree(consulta.getResponse().getContentAsString()).get("imagemUrl").asText();
        var uri = java.net.URI.create(imagemUrl);
        var parametros = java.net.URLDecoder.decode(uri.getRawQuery(), java.nio.charset.StandardCharsets.UTF_8)
                .split("&");
        String expires = parametros[0].substring("expires=".length());
        String signature = parametros[1].substring("signature=".length());
        mvc.perform(get(uri.getRawPath()).param("expires", expires).param("signature", signature))
                .andExpect(status().isOk())
                .andExpect(content().contentType("image/webp"))
                .andExpect(content().bytes(ImagemWebpTeste.bytes()));
    }

    @Test
    void uploadImagemJpegEPngConverteParaWebpNoServidorPersisteERecupera() throws Exception {
        String caminho = "empresas/" + empresa1.getId() + "/produtos/" + produto1.getId()
                + "/00000000-0000-0000-0000-000000000099.webp";
        var arquivoCapturado = org.mockito.ArgumentCaptor.forClass(org.springframework.web.multipart.MultipartFile.class);
        org.mockito.Mockito.when(arquivoStorageService.salvarImagemProduto(
                org.mockito.ArgumentMatchers.eq(empresa1.getId()), org.mockito.ArgumentMatchers.eq(produto1.getId()),
                arquivoCapturado.capture())).thenReturn(caminho);

        java.awt.image.BufferedImage img = new java.awt.image.BufferedImage(48, 32, java.awt.image.BufferedImage.TYPE_INT_RGB);
        java.io.ByteArrayOutputStream jpegOut = new java.io.ByteArrayOutputStream();
        javax.imageio.ImageIO.write(img, "jpg", jpegOut);
        MockMultipartFile jpeg = new MockMultipartFile("arquivo", "camera.jpg", "image/jpeg", jpegOut.toByteArray());

        mvc.perform(multipart("/produtos/{id}/imagem", produto1.getId()).file(jpeg)
                        .header(HttpHeaders.AUTHORIZATION, authorization))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.imagemPath").value(caminho));

        org.springframework.web.multipart.MultipartFile salvoNoOci = arquivoCapturado.getValue();
        assertThat(salvoNoOci.getContentType()).isEqualTo("image/webp");
        assertThat(salvoNoOci.getOriginalFilename()).isEqualTo("camera.webp");
        byte[] bytesGravados = salvoNoOci.getBytes();
        assertThat(new String(bytesGravados, 0, 4, java.nio.charset.StandardCharsets.US_ASCII)).isEqualTo("RIFF");
        assertThat(new String(bytesGravados, 8, 4, java.nio.charset.StandardCharsets.US_ASCII)).isEqualTo("WEBP");
    }

    @Test
    void linkDeImagemExpiradoForjadoOuDeOutraEmpresaNaoLêObjeto() throws Exception {
        String caminho = "empresas/" + empresa1.getId() + "/produtos/" + produto1.getId()
                + "/00000000-0000-0000-0000-000000000043.webp";
        String outroTenant = imagemLinkSigner.url(caminho, empresa2.getId(), produto1.getId());
        assertThat(outroTenant).isNull();
        String linkExpirado = imagemLinkSigner.url(caminho, empresa1.getId(), produto1.getId());
        var uriExpirado = java.net.URI.create(linkExpirado);
        var partes = uriExpirado.getRawQuery().split("&");
        long expirado = Long.parseLong(partes[0].substring("expires=".length())) - 3600;
        String assinaturaValida = partes[1].substring("signature=".length());

        String caminhoOutroTenant = "/imagens/produtos/" + empresa2.getId() + "/" + produto1.getId();
        mvc.perform(get(caminhoOutroTenant).param("expires", partes[0].substring("expires=".length()))
                        .param("signature", assinaturaValida))
                .andExpect(status().isNotFound());
        mvc.perform(get(uriExpirado.getRawPath()).param("expires", Long.toString(expirado)).param("signature", assinaturaValida))
                .andExpect(status().isNotFound());
        mvc.perform(get(uriExpirado.getRawPath()).param("expires", partes[0].substring("expires=".length()))
                        .param("signature", "forjada"))
                .andExpect(status().isNotFound());
        org.mockito.Mockito.verify(arquivoStorageService, org.mockito.Mockito.never()).lerImagem(org.mockito.ArgumentMatchers.any());
    }

    @Test
    void uploadImagemRecusaSemAutenticacaoEProdutoDeOutraEmpresa() throws Exception {
        MockMultipartFile imagem = new MockMultipartFile("arquivo", "foto.webp", "image/webp", ImagemWebpTeste.bytes());
        mvc.perform(multipart("/produtos/{id}/imagem", produto1.getId()).file(imagem))
                .andExpect(status().isUnauthorized());
        mvc.perform(multipart("/produtos/{id}/imagem", produto1.getId()).file(imagem)
                        .header(HttpHeaders.AUTHORIZATION, "Bearer token-invalido"))
                .andExpect(status().isUnauthorized());
        mvc.perform(multipart("/produtos/{id}/imagem", produto2.getId()).file(imagem)
                        .header(HttpHeaders.AUTHORIZATION, authorization))
                .andExpect(status().isNotFound());
        org.mockito.Mockito.verify(arquivoStorageService, org.mockito.Mockito.never())
                .salvarImagemProduto(org.mockito.ArgumentMatchers.any(), org.mockito.ArgumentMatchers.any(), org.mockito.ArgumentMatchers.any());
    }

    @Test
    void uploadImagemInvalidaRetornaErroHttpAdequado() throws Exception {
        MockMultipartFile arquivo = new MockMultipartFile("arquivo", "foto.txt", "text/plain", new byte[]{1, 2, 3});
        mvc.perform(multipart("/produtos/{id}/imagem", produto1.getId()).file(arquivo)
                        .header(HttpHeaders.AUTHORIZATION, authorization))
                .andExpect(status().isBadRequest())
                .andExpect(content().string("Envie uma imagem WebP válida."));
        org.mockito.Mockito.verify(arquivoStorageService, org.mockito.Mockito.never())
                .salvarImagemProduto(org.mockito.ArgumentMatchers.any(), org.mockito.ArgumentMatchers.any(), org.mockito.ArgumentMatchers.any());
    }

    @Test
    void uploadRejeitaConteudoQueNaoEWebpMesmoComMimeForjado() throws Exception {
        MockMultipartFile arquivo = new MockMultipartFile("arquivo", "foto.webp", "image/webp", new byte[]{1, 2, 3, 4});
        mvc.perform(multipart("/produtos/{id}/imagem", produto1.getId()).file(arquivo)
                        .header(HttpHeaders.AUTHORIZATION, authorization))
                .andExpect(status().isBadRequest())
                .andExpect(content().string("O conteúdo do arquivo não corresponde a uma imagem WebP."));
    }

    @Test
    void uploadImagemAcimaDoLimiteRetorna413() throws Exception {
        MockMultipartFile arquivo = new MockMultipartFile("arquivo", "foto.webp", "image/webp",
                new byte[(2 * 1024 * 1024) + 1]);
        mvc.perform(multipart("/produtos/{id}/imagem", produto1.getId()).file(arquivo)
                        .header(HttpHeaders.AUTHORIZATION, authorization))
                .andExpect(status().isPayloadTooLarge())
                .andExpect(content().string("A imagem deve ter no máximo 2 MB."));
    }

    @Test
    void falhaDoArmazenamentoRetorna502SemAlterarReferenciaAtual() throws Exception {
        String anterior = "empresas/" + empresa1.getId() + "/produtos/" + produto1.getId()
                + "/00000000-0000-0000-0000-000000000044.webp";
        produto1.setImagemPath(anterior);
        produtos.saveAndFlush(produto1);
        org.mockito.Mockito.when(arquivoStorageService.salvarImagemProduto(
                org.mockito.ArgumentMatchers.eq(empresa1.getId()), org.mockito.ArgumentMatchers.eq(produto1.getId()),
                org.mockito.ArgumentMatchers.any())).thenThrow(new br.com.novexa.erp.exception.FalhaArmazenamentoException(
                "O armazenamento recusou a imagem (HTTP 403).", new RuntimeException("resposta privada")));
        MockMultipartFile arquivo = new MockMultipartFile("arquivo", "foto.webp", "image/webp", ImagemWebpTeste.bytes());

        mvc.perform(multipart("/produtos/{id}/imagem", produto1.getId()).file(arquivo)
                        .header(HttpHeaders.AUTHORIZATION, authorization))
                .andExpect(status().isBadGateway())
                .andExpect(content().string("O armazenamento recusou a imagem (HTTP 403)."));
        entityManager.flush();
        entityManager.clear();
        assertThat(produtos.findById(produto1.getId()).orElseThrow().getImagemPath()).isEqualTo(anterior);
    }

    @Test
    void edicaoComImagemPreservaSaldoNegativoHistorico() throws Exception {
        produto1.setEstoqueAtual(new BigDecimal("-4.000"));
        produtos.saveAndFlush(produto1);
        Map<String, Object> dados = dados();
        dados.put("nome", "Produto editado com saldo legado");

        mvc.perform(put("/produtos/{id}", produto1.getId()).header(HttpHeaders.AUTHORIZATION, authorization)
                        .contentType(MediaType.APPLICATION_JSON).content(json.writeValueAsBytes(dados)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.estoqueAtual").value(-4.0));
        String caminho = "empresas/" + empresa1.getId() + "/produtos/" + produto1.getId()
                + "/00000000-0000-0000-0000-000000000046.webp";
        org.mockito.Mockito.when(arquivoStorageService.salvarImagemProduto(
                org.mockito.ArgumentMatchers.eq(empresa1.getId()), org.mockito.ArgumentMatchers.eq(produto1.getId()),
                org.mockito.ArgumentMatchers.any())).thenReturn(caminho);
        org.mockito.Mockito.when(arquivoStorageService.obterUrlPublica(caminho, empresa1.getId(), produto1.getId()))
                .thenAnswer(inv -> imagemLinkSigner.url(caminho, empresa1.getId(), produto1.getId()));
        MockMultipartFile imagem = new MockMultipartFile("arquivo", "foto.webp", "image/webp", ImagemWebpTeste.bytes());
        mvc.perform(multipart("/produtos/{id}/imagem", produto1.getId()).file(imagem)
                        .header(HttpHeaders.AUTHORIZATION, authorization))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.imagemPath").value(caminho))
                .andExpect(jsonPath("$.estoqueAtual").value(-4.0));
        entityManager.flush();
        entityManager.clear();
        ProdutoEntity salvo = produtos.findById(produto1.getId()).orElseThrow();
        assertThat(salvo.getEstoqueAtual()).isEqualByComparingTo("-4.000");
        assertThat(salvo.getImagemPath()).isEqualTo(caminho);
    }

    @ParameterizedTest
    @CsvSource({"GET,/produtos", "GET,/produtos/buscar?termo=Produto", "GET,/produtos/1",
            "POST,/produtos", "PUT,/produtos/1", "DELETE,/produtos/1"})
    void todosOsEndpointsExigemJwtValido(String metodo, String url) throws Exception {
        mvc.perform(request(HttpMethod.valueOf(metodo), url)).andExpect(status().isUnauthorized());
        mvc.perform(request(HttpMethod.valueOf(metodo), url)
                        .header(HttpHeaders.AUTHORIZATION, "Bearer token-invalido"))
                .andExpect(status().isUnauthorized());
        assertThat(produtos.count()).isEqualTo(2);
    }

    @Test
    void buscaPorTermoFuncionaSemParametroEmpresaId() throws Exception {
        mvc.perform(get("/produtos/buscar").param("termo", "Produto")
                        .header(HttpHeaders.AUTHORIZATION, authorization))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1))
                .andExpect(jsonPath("$[0].id").value(produto1.getId()));
    }

    @ParameterizedTest
    @ValueSource(booleans = {false, true})
    void saldoForjadoNoCadastroOuEdicaoNaoAlteraEstoque(boolean editar) throws Exception {
        produto1.setEstoqueAtual(new BigDecimal("10"));
        entityManager.flush();
        entityManager.clear();
        Map<String, Object> dados = dados();
        dados.put("estoqueAtual", 999);
        dados.put("empresaId", empresa2.getId());
        var request = editar ? put("/produtos/" + produto1.getId()) : post("/produtos");
        var resultado = mvc.perform(request.header(HttpHeaders.AUTHORIZATION, authorization)
                        .contentType(MediaType.APPLICATION_JSON).content(json.writeValueAsBytes(dados)))
                .andExpect(status().is(editar ? 200 : 201))
                .andExpect(jsonPath("$.estoqueAtual").value(editar ? 10 : 0))
                .andExpect(jsonPath("$.empresaId").value(empresa1.getId()))
                .andReturn();
        Long id = json.readTree(resultado.getResponse().getContentAsString()).get("id").asLong();
        entityManager.flush();
        entityManager.clear();
        assertThat(produtos.findById(id).orElseThrow().getEstoqueAtual())
                .isEqualByComparingTo(editar ? "10" : "0");
    }

    private Map<String, Object> dados() {
        return new HashMap<>(Map.of("nome", "Produto alterado", "unidadeMedida", "UN", "precoVenda", 25));
    }
    @ParameterizedTest @ValueSource(strings = {"", " "})
    void termoVazioNaoCarregaCatalogo(String termo) throws Exception {
        mvc.perform(get("/produtos/buscar").param("termo", termo).header(HttpHeaders.AUTHORIZATION, authorization))
                .andExpect(status().isOk()).andExpect(jsonPath("$.length()").value(0));
    }

    @ParameterizedTest @ValueSource(booleans = {false, true})
    void buscaLimitadaPriorizaCodigoExatoMesmoDepoisDeDezNomes(boolean codigoInterno) throws Exception {
        String termo = codigoInterno ? "sku-001" : "7891234567890";
        for (int i = 0; i < 15; i++) {
            ProdutoEntity p = new ProdutoEntity();
            p.setEmpresa(empresa1); p.setNome("A " + termo + " " + String.format("%02d", i));
            p.setUnidadeMedida("UN"); p.setPrecoVenda(BigDecimal.ONE);
            produtos.save(p);
        }
        entityManager.flush();
        var resultado = mvc.perform(get("/produtos/buscar").param("termo", termo)
                        .header(HttpHeaders.AUTHORIZATION, authorization))
                .andExpect(status().isOk()).andExpect(jsonPath("$.length()").value(10))
                .andExpect(jsonPath("$[0].id").value(produto1.getId())).andReturn();
        var lista = json.readTree(resultado.getResponse().getContentAsString());
        assertThat(lista.get(1).get("nome").asText()).endsWith("00");
        assertThat(lista.get(9).get("nome").asText()).endsWith("08");
    }
    @Test void buscaRapidaNaoRetornaInativosNemProdutoDeOutroTenant() throws Exception {
        produto1.setAtivo(false); entityManager.flush();
        mvc.perform(get("/produtos/buscar?termo=Produto").header(HttpHeaders.AUTHORIZATION, authorization))
                .andExpect(status().isOk()).andExpect(jsonPath("$.length()").value(0));
        mvc.perform(get("/produtos/buscar?termo=").header(HttpHeaders.AUTHORIZATION, authorization))
                .andExpect(status().isOk()).andExpect(jsonPath("$.length()").value(0));
        mvc.perform(get("/produtos?situacao=inativos").header(HttpHeaders.AUTHORIZATION, authorization))
                .andExpect(status().isOk()).andExpect(jsonPath("$.totalItems").value(1));
    }
    @ParameterizedTest @ValueSource(strings = {"precoVenda", "precoCusto", "estoqueMinimo"})
    void cadastroRejeitaPrecisaoQueSeriaArredondadaPeloBanco(String campo) throws Exception {
        var p = dados(); p.put(campo, new BigDecimal(campo.equals("estoqueMinimo") ? "0.0001" : "0.001"));
        mvc.perform(post("/produtos").header(HttpHeaders.AUTHORIZATION, authorization).contentType(MediaType.APPLICATION_JSON)
                .content(json.writeValueAsBytes(p))).andExpect(status().isBadRequest());
        assertThat(produtos.count()).isEqualTo(2);
    }

    private EmpresaEntity empresa(String nome, String cnpj) {
        EmpresaEntity empresa = new EmpresaEntity();
        empresa.setRazaoSocial(nome);
        empresa.setCnpj(cnpj);
        empresa.setAtivo(true);
        return empresas.saveAndFlush(empresa);
    }

    private ProdutoEntity produto(EmpresaEntity empresa) {
        ProdutoEntity produto = new ProdutoEntity();
        produto.setEmpresa(empresa);
        produto.setNome("Produto de teste");
        produto.setCodigoInterno("SKU-001");
        produto.setCodigoBarras("7891234567890");
        produto.setUnidadeMedida("UN");
        produto.setPrecoVenda(new BigDecimal("19.90"));
        return produtos.saveAndFlush(produto);
    }
}
