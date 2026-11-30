package br.com.novexa.erp.controller;

import br.com.novexa.erp.entity.EmpresaEntity;
import br.com.novexa.erp.entity.PerfilUsuario;
import br.com.novexa.erp.entity.ProdutoEntity;
import br.com.novexa.erp.repository.EmpresaRepository;
import br.com.novexa.erp.repository.ProdutoRepository;
import br.com.novexa.erp.repository.UsuarioRepository;
import br.com.novexa.erp.service.JwtService;
import br.com.novexa.erp.storage.ArquivoStorageService;
import br.com.novexa.erp.support.AutenticacaoTeste;
import jakarta.persistence.EntityManager;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledIfEnvironmentVariable;
import org.junit.jupiter.api.io.TempDir;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.web.multipart.MultipartFile;

import javax.imageio.ImageIO;
import java.awt.image.BufferedImage;
import java.io.ByteArrayOutputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicReference;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.when;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT, properties = {
        "spring.datasource.url=jdbc:h2:mem:produto-imagem-frontend-api;MODE=PostgreSQL;DB_CLOSE_DELAY=-1",
        "spring.datasource.username=sa",
        "spring.datasource.password=",
        "spring.datasource.driver-class-name=org.h2.Driver",
        "spring.jpa.hibernate.ddl-auto=create-drop",
        "spring.jpa.show-sql=false",
        "spring.flyway.enabled=false",
        "novexa.jwt.secret=01234567890123456789012345678901",
        "novexa.jwt.expiration-ms=600000",
        "novexa.api.public-base-url=https://api.test",
        "spring.servlet.multipart.max-file-size=10MB",
        "spring.servlet.multipart.max-request-size=11MB"
})
@EnabledIfEnvironmentVariable(named = "NOVEXA_FRONTEND_BACKEND_IT", matches = "true")
class ProdutoImagemFrontendBackendIntegrationTest {
    @LocalServerPort
    private int porta;

    @Autowired private EmpresaRepository empresas;
    @Autowired private ProdutoRepository produtos;
    @Autowired private UsuarioRepository usuarios;
    @Autowired private JwtService jwtService;
    @Autowired private EntityManager entityManager;
    @MockitoBean private ArquivoStorageService arquivoStorage;

    @TempDir
    Path diretorioTemporario;

    private EmpresaEntity empresa;
    private ProdutoEntity produto;
    private String jwt;

    @BeforeEach
    void prepararDadosSinteticos() {
        empresa = new EmpresaEntity();
        empresa.setRazaoSocial("Empresa sintética integração imagem");
        empresa.setCnpj("11222333000181");
        empresa.setAtivo(true);
        empresa = empresas.saveAndFlush(empresa);

        produto = new ProdutoEntity();
        produto.setEmpresa(empresa);
        produto.setNome("Produto sintético integração imagem");
        produto.setCodigoInterno("IMG-IT-01");
        produto.setUnidadeMedida("UN");
        produto.setPrecoVenda(java.math.BigDecimal.TEN);
        produto = produtos.saveAndFlush(produto);
        jwt = AutenticacaoTeste.token(usuarios, jwtService, empresa, PerfilUsuario.USUARIO, "02360684663");
    }

    @Test
    void frontendEnviaJpegOriginalEBackendConvertePersisteELeImagem() throws Exception {
        String caminhoImagem = "empresas/" + empresa.getId() + "/produtos/" + produto.getId()
                + "/frontend-integration.webp";
        AtomicReference<MultipartFile> imagemArmazenada = new AtomicReference<>();
        when(arquivoStorage.salvarImagemProduto(eq(empresa.getId()), eq(produto.getId()), any(MultipartFile.class)))
                .thenAnswer(invocacao -> {
                    imagemArmazenada.set(invocacao.getArgument(2));
                    return caminhoImagem;
                });
        when(arquivoStorage.obterUrlPublica(caminhoImagem, empresa.getId(), produto.getId()))
                .thenReturn("https://api.test/imagens/produtos/teste");

        Path arquivoJpeg = diretorioTemporario.resolve("camera.jpg");
        Files.write(arquivoJpeg, jpegMaiorQueDoisMiB());
        Path frontend = localizarFrontend();

        ProcessBuilder comando = new ProcessBuilder("node", "tests/support/produto-imagem-backend.integration.mjs")
                .directory(frontend.toFile())
                .redirectErrorStream(true);
        comando.environment().put("NOVEXA_TEST_API_URL", "http://127.0.0.1:" + porta);
        comando.environment().put("NOVEXA_TEST_PRODUCT_ID", produto.getId().toString());
        comando.environment().put("NOVEXA_TEST_JWT", jwt.substring("Bearer ".length()));
        comando.environment().put("NOVEXA_TEST_IMAGE_PATH", arquivoJpeg.toString());
        comando.environment().put("NOVEXA_TEST_EXPECTED_IMAGE_PATH", caminhoImagem);

        Process processo = comando.start();
        boolean concluiu = processo.waitFor(90, TimeUnit.SECONDS);
        if (!concluiu) {
            processo.destroyForcibly();
            throw new AssertionError("O teste HTTP do frontend não concluiu em 90 segundos.");
        }

        String saida = new String(processo.getInputStream().readAllBytes(), StandardCharsets.UTF_8);
        assertThat(processo.exitValue()).as(saida).isZero();
        assertThat(saida).contains("HYBRID_FRONTEND_BACKEND_HTTP_PASS");

        MultipartFile webpArmazenado = imagemArmazenada.get();
        assertThat(webpArmazenado).isNotNull();
        assertThat(webpArmazenado.getContentType()).isEqualTo("image/webp");
        assertThat(webpArmazenado.getOriginalFilename()).endsWith(".webp");
        byte[] bytesWebp = webpArmazenado.getBytes();
        assertThat(new String(bytesWebp, 0, 4, StandardCharsets.US_ASCII)).isEqualTo("RIFF");
        assertThat(new String(bytesWebp, 8, 4, StandardCharsets.US_ASCII)).isEqualTo("WEBP");
        assertThat(bytesWebp.length)
                .isLessThanOrEqualTo(br.com.novexa.erp.storage.ProdutoImagemProcessador.LIMITE_ARMAZENAMENTO_WEBP_BYTES);

        entityManager.clear();
        assertThat(produtos.findById(produto.getId()).orElseThrow().getImagemPath()).isEqualTo(caminhoImagem);
    }

    private byte[] jpegMaiorQueDoisMiB() throws Exception {
        BufferedImage imagem = new BufferedImage(32, 32, BufferedImage.TYPE_INT_RGB);
        ByteArrayOutputStream bytes = new ByteArrayOutputStream();
        assertThat(ImageIO.write(imagem, "jpg", bytes)).isTrue();
        int tamanhoAlvo = (2 * 1024 * 1024) + 1;
        bytes.write(new byte[tamanhoAlvo - bytes.size()]);
        return bytes.toByteArray();
    }

    private Path localizarFrontend() {
        Path raiz = Path.of("").toAbsolutePath();
        while (raiz != null && !Files.isRegularFile(raiz.resolve("frontend").resolve("package.json"))) {
            raiz = raiz.getParent();
        }
        if (raiz == null) {
            throw new IllegalStateException("Não foi possível localizar o frontend para o teste de integração.");
        }
        return raiz.resolve("frontend");
    }
}
