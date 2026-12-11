package br.com.novexa.erp.config;

import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledIfSystemProperty;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.client.TestRestTemplate;
import org.springframework.core.env.Environment;
import org.springframework.http.*;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;

import java.sql.DriverManager;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;

import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.jupiter.api.Assertions.assertThrows;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT, properties = {
        "novexa.jwt.secret=01234567890123456789012345678901",
        "oci.region=us-ashburn-1", "oci.namespace=novexa-test", "oci.bucket=novexa-image-test-prodconfig",
        "novexa.api.public-base-url=https://api.test",
        "supabase.url=https://storage.test",
        "supabase.bucket=produtos", "novexa.cors.allowed-origins=https://app.test"
})
@ActiveProfiles("prod")
@EnabledIfSystemProperty(named = "novexa.test.production.jdbc-url", matches = "jdbc:postgresql:.*")
class ProductionPostgresTest {
    private static final String SCHEMA = "teste_producao_" + UUID.randomUUID().toString().replace("-", "");
    private static final String URL = System.getProperty("novexa.test.production.jdbc-url");
    private static final String USER = System.getProperty("novexa.test.production.jdbc-user", "postgres");
    private static final String PASSWORD = System.getProperty("novexa.test.production.jdbc-password", "synthetic-test-password");
    @Autowired TestRestTemplate http;
    @Autowired Environment environment;

    @DynamicPropertySource static void postgres(DynamicPropertyRegistry p) {
        p.add("spring.datasource.url", () -> URL + (URL.contains("?") ? "&" : "?") + "currentSchema=" + SCHEMA);
        p.add("spring.datasource.username", () -> USER);
        p.add("spring.datasource.password", () -> PASSWORD);
        p.add("spring.flyway.default-schema", () -> SCHEMA);
        p.add("spring.flyway.schemas", () -> SCHEMA);
    }

    @Test void probesPublicosSemDetalhesEOutrosActuatorsNaoExpostos() {
        for (String path : new String[]{"/actuator/health", "/actuator/health/liveness", "/actuator/health/readiness"}) {
            var r = http.getForEntity(path, Map.class);
            assertThat(r.getStatusCode()).isEqualTo(HttpStatus.OK);
            assertThat(r.getBody()).containsEntry("status", "UP").doesNotContainKeys("components", "details");
            assertThat(r.getBody().keySet()).allMatch(key -> key.equals("status") || key.equals("groups"));
            assertThat(r.getHeaders().getFirst("X-Request-ID")).isNotBlank();
        }
        for (String path : new String[]{"/actuator/env", "/actuator/configprops", "/actuator/loggers", "/actuator/metrics"})
            assertThat(http.getForEntity(path, String.class).getStatusCode()).isEqualTo(HttpStatus.UNAUTHORIZED);
        assertThat(environment.getProperty("spring.jpa.hibernate.ddl-auto")).isEqualTo("validate");
        assertThat(environment.getProperty("spring.flyway.enabled")).isEqualTo("true");
        assertThat(environment.getProperty("spring.flyway.baseline-on-migrate")).isEqualTo("false");
        assertThat(environment.getProperty("server.shutdown")).isEqualTo("graceful");
    }

    @Test void errosNaoExibemExcecaoOuStacktraceERecebemId() {
        var headers = new HttpHeaders(); headers.set("X-Request-ID", "producao-erro-123");
        headers.setContentType(MediaType.APPLICATION_JSON);
        var r = http.postForEntity("/auth/login", new HttpEntity<>("{", headers), String.class);
        assertThat(r.getStatusCode()).isEqualTo(HttpStatus.BAD_REQUEST);
        assertThat(r.getHeaders().getFirst("X-Request-ID")).isEqualTo("producao-erro-123");
        assertThat(r.getBody()).doesNotContain("Exception", "trace", "br.com.novexa", "postgres", "password", "synthetic");
    }

    @Test void corsExplicitoEHeadersProtegemApi() {
        var headers = new HttpHeaders(); headers.setOrigin("https://app.test");
        headers.setAccessControlRequestMethod(HttpMethod.POST);
        headers.setAccessControlRequestHeaders(java.util.List.of("Authorization", "Content-Type", "X-Request-ID"));
        var r = http.exchange("/auth/login", HttpMethod.OPTIONS, new HttpEntity<>(headers), String.class);
        assertThat(r.getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(r.getHeaders().getAccessControlAllowOrigin()).isEqualTo("https://app.test");
        headers.setOrigin("https://nao-permitido.test");
        assertThat(http.exchange("/auth/login", HttpMethod.OPTIONS, new HttpEntity<>(headers), String.class)
                .getStatusCode()).isEqualTo(HttpStatus.FORBIDDEN);
        var protectedResponse = http.getForEntity("/usuarios", String.class);
        assertThat(protectedResponse.getStatusCode()).isEqualTo(HttpStatus.UNAUTHORIZED);
        assertThat(protectedResponse.getHeaders().getFirst("X-Content-Type-Options")).isEqualTo("nosniff");
        assertThat(protectedResponse.getHeaders().getFirst("X-Frame-Options")).isEqualTo("DENY");
        assertThat(protectedResponse.getHeaders().getFirst("Content-Security-Policy")).contains("default-src 'none'");
        assertThat(protectedResponse.getHeaders().getFirst("Referrer-Policy")).isEqualTo("no-referrer");
    }

    @Test void galeriaPostgresSerializaEscritoresESincronizaImagemLegada() throws Exception {
        long empresaId = criarEmpresa();
        String imagemNaCriacao = "supabase://synthetic/legacy-create.webp";
        long produtoCriadoComImagem = criarProdutoComImagem(empresaId, "produto criado com legado", imagemNaCriacao);
        assertThat(imagemNaPosicao(empresaId, produtoCriadoComImagem, 0)).isEqualTo(imagemNaCriacao);

        long produtoLegado = criarProduto(empresaId, "produto legado");
        String principal = caminho(empresaId, produtoLegado);
        atualizarImagemLegada(empresaId, produtoLegado, principal);
        assertThat(imagemNaPosicao(empresaId, produtoLegado, 0)).isEqualTo(principal);

        String complementar = caminho(empresaId, produtoLegado);
        inserirImagem(empresaId, produtoLegado, 1, complementar);
        String principalAtualizada = caminho(empresaId, produtoLegado);
        atualizarImagemLegada(empresaId, produtoLegado, principalAtualizada);
        assertThat(imagemNaPosicao(empresaId, produtoLegado, 0)).isEqualTo(principalAtualizada);

        atualizarImagemLegada(empresaId, produtoLegado, null);
        assertThat(imagemNaPosicao(empresaId, produtoLegado, 0)).isEqualTo(complementar);
        assertThat(imagemLegada(empresaId, produtoLegado)).isEqualTo(complementar);

        long produtoConcorrente = criarProduto(empresaId, "produto concorrente");
        var primeiroInserido = new CountDownLatch(1);
        var liberarPrimeiroCommit = new CountDownLatch(1);
        var segundaEscritaIniciada = new CountDownLatch(1);
        var pool = Executors.newFixedThreadPool(2);
        var primeiro = pool.submit(() -> {
            inserirConcorrente(empresaId, produtoConcorrente, 0, primeiroInserido, liberarPrimeiroCommit);
            return null;
        });
        var segundo = pool.submit(() -> {
            if (!primeiroInserido.await(5, TimeUnit.SECONDS)) throw new AssertionError("primeira inclusão não iniciou");
            segundaEscritaIniciada.countDown();
            inserirConcorrente(empresaId, produtoConcorrente, 1, null, null);
            return null;
        });
        try {
            assertThat(primeiroInserido.await(5, TimeUnit.SECONDS)).isTrue();
            assertThat(segundaEscritaIniciada.await(5, TimeUnit.SECONDS)).isTrue();
            Thread.sleep(150);
            assertThat(segundo.isDone()).isFalse();
            liberarPrimeiroCommit.countDown();
            primeiro.get(5, TimeUnit.SECONDS);
            segundo.get(5, TimeUnit.SECONDS);
        } finally {
            liberarPrimeiroCommit.countDown();
            pool.shutdownNow();
            assertThat(pool.awaitTermination(5, TimeUnit.SECONDS)).isTrue();
        }

        assertThat(contagemGaleria(empresaId, produtoConcorrente)).isEqualTo(2);
        assertThat(imagemNaPosicao(empresaId, produtoConcorrente, 0)).isNotBlank();
        assertThat(imagemNaPosicao(empresaId, produtoConcorrente, 1)).isNotBlank();
        assertThat(imagemLegada(empresaId, produtoConcorrente))
                .isEqualTo(imagemNaPosicao(empresaId, produtoConcorrente, 0));

        String terceira = caminho(empresaId, produtoConcorrente);
        inserirImagem(empresaId, produtoConcorrente, 2, terceira);
        assertThat(contagemGaleria(empresaId, produtoConcorrente)).isEqualTo(3);
        SQLException quarta = assertThrows(SQLException.class,
                () -> inserirImagem(empresaId, produtoConcorrente, 3, caminho(empresaId, produtoConcorrente)));
        assertThat(quarta.getSQLState()).isEqualTo("23514");
        SQLException outraEmpresa = assertThrows(SQLException.class,
                () -> inserirImagem(empresaId + 1, produtoConcorrente, 0, caminho(empresaId, produtoConcorrente)));
        assertThat(outraEmpresa.getSQLState()).isEqualTo("23503");
        try (var c = DriverManager.getConnection(urlComSchema(), USER, PASSWORD);
             var s = c.prepareStatement("DELETE FROM produtos WHERE id=? AND empresa_id=?")) {
            s.setLong(1, produtoConcorrente); s.setLong(2, empresaId);
            assertThat(s.executeUpdate()).isEqualTo(1);
        }
        assertThat(contagemGaleria(empresaId, produtoConcorrente)).isZero();
    }

    @Test void promocoesSubstituicoesERemocoesSimultaneasPreservamInvariantes() throws Exception {
        long empresaId = criarEmpresa();
        long produtoId = criarProduto(empresaId, "produto com alteracoes simultaneas");
        inserirImagem(empresaId, produtoId, 0, caminho(empresaId, produtoId));
        inserirImagem(empresaId, produtoId, 1, caminho(empresaId, produtoId));
        inserirImagem(empresaId, produtoId, 2, caminho(empresaId, produtoId));

        String trocaPrincipalComplementar = "UPDATE produto_imagem SET posicao = CASE posicao "
                + "WHEN 0 THEN 1 WHEN 1 THEN 0 ELSE posicao END WHERE empresa_id = " + empresaId
                + " AND produto_id = " + produtoId + " AND posicao < 2";
        executarDuasTransacoesSerializadas(empresaId, produtoId, trocaPrincipalComplementar);
        assertThat(contagemGaleria(empresaId, produtoId)).isEqualTo(3);
        assertThat(imagemLegada(empresaId, produtoId))
                .isEqualTo(imagemNaPosicao(empresaId, produtoId, 0));

        String novaPrincipal = caminho(empresaId, produtoId);
        String novoComplemento = caminho(empresaId, produtoId);
        executarDuasTransacoesEmSequencia(empresaId, produtoId,
                "UPDATE produto_imagem SET objeto_path = '" + novaPrincipal + "' WHERE empresa_id = " + empresaId
                        + " AND produto_id = " + produtoId + " AND posicao = 0",
                "UPDATE produto_imagem SET objeto_path = '" + novoComplemento + "' WHERE empresa_id = " + empresaId
                        + " AND produto_id = " + produtoId + " AND posicao = 1");
        assertThat(imagemNaPosicao(empresaId, produtoId, 0)).isEqualTo(novaPrincipal);
        assertThat(imagemNaPosicao(empresaId, produtoId, 1)).isEqualTo(novoComplemento);
        assertThat(imagemLegada(empresaId, produtoId)).isEqualTo(novaPrincipal);

        executarDuasTransacoesEmSequencia(empresaId, produtoId,
                "DELETE FROM produto_imagem WHERE empresa_id = " + empresaId + " AND produto_id = " + produtoId
                        + " AND posicao = 2",
                "DELETE FROM produto_imagem WHERE empresa_id = " + empresaId + " AND produto_id = " + produtoId
                        + " AND posicao = 1");
        assertThat(contagemGaleria(empresaId, produtoId)).isEqualTo(1);
        assertThat(imagemNaPosicao(empresaId, produtoId, 0)).isEqualTo(novaPrincipal);
        assertThat(imagemLegada(empresaId, produtoId)).isEqualTo(novaPrincipal);
    }

    private void executarDuasTransacoesSerializadas(long empresaId, long produtoId, String sql) throws Exception {
        executarDuasTransacoesEmSequencia(empresaId, produtoId, sql, sql);
    }

    private void executarDuasTransacoesEmSequencia(long empresaId, long produtoId,
                                                    String primeiroSql, String segundoSql) throws Exception {
        var primeiraAplicada = new CountDownLatch(1);
        var liberarPrimeira = new CountDownLatch(1);
        var segundaIniciada = new CountDownLatch(1);
        var pool = Executors.newFixedThreadPool(2);
        try {
            java.util.concurrent.Callable<Void> primeiraAcao = () -> {
                executarTransacaoImagem(primeiroSql, primeiraAplicada, liberarPrimeira);
                return null;
            };
            var primeira = pool.submit(primeiraAcao);
            assertThat(primeiraAplicada.await(5, TimeUnit.SECONDS)).isTrue();
            java.util.concurrent.Callable<Void> segundaAcao = () -> {
                segundaIniciada.countDown();
                executarTransacaoImagem(segundoSql, null, null);
                return null;
            };
            var segunda = pool.submit(segundaAcao);
            assertThat(segundaIniciada.await(5, TimeUnit.SECONDS)).isTrue();
            Thread.sleep(150);
            assertThat(segunda.isDone()).isFalse();
            liberarPrimeira.countDown();
            primeira.get(5, TimeUnit.SECONDS);
            segunda.get(5, TimeUnit.SECONDS);
        } finally {
            liberarPrimeira.countDown();
            pool.shutdownNow();
            assertThat(pool.awaitTermination(5, TimeUnit.SECONDS)).isTrue();
        }
        assertThat(contagemGaleria(empresaId, produtoId)).isBetween(1L, 3L);
    }

    private void executarTransacaoImagem(String sql, CountDownLatch aplicada, CountDownLatch liberarCommit)
            throws Exception {
        try (var c = DriverManager.getConnection(urlComSchema(), USER, PASSWORD)) {
            c.setAutoCommit(false);
            try (var s = c.createStatement()) {
                s.execute("SET LOCAL statement_timeout = '5s'");
                s.executeUpdate(sql);
            }
            if (aplicada != null) aplicada.countDown();
            if (liberarCommit != null && !liberarCommit.await(5, TimeUnit.SECONDS)) {
                throw new AssertionError("commit concorrente nÃ£o foi liberado");
            }
            c.commit();
        }
    }

    private long criarEmpresa() throws Exception {
        try (var c = DriverManager.getConnection(urlComSchema(), USER, PASSWORD);
             var s = c.prepareStatement("INSERT INTO empresas (razao_social, nome_fantasia, ativo) "
                     + "VALUES ('INT synthetic', 'INT synthetic', TRUE) RETURNING id")) {
            try (ResultSet r = s.executeQuery()) { r.next(); return r.getLong(1); }
        }
    }

    private long criarProduto(long empresaId, String nome) throws Exception {
        try (var c = DriverManager.getConnection(urlComSchema(), USER, PASSWORD);
             var s = c.prepareStatement("INSERT INTO produtos (empresa_id,nome,unidade_medida,preco_venda,data_cadastro) "
                     + "VALUES (?,?,'UN',10,CURRENT_TIMESTAMP) RETURNING id")) {
            s.setLong(1, empresaId); s.setString(2, nome);
            try (ResultSet r = s.executeQuery()) { r.next(); return r.getLong(1); }
        }
    }

    private long criarProdutoComImagem(long empresaId, String nome, String path) throws Exception {
        try (var c = DriverManager.getConnection(urlComSchema(), USER, PASSWORD);
             var s = c.prepareStatement("INSERT INTO produtos "
                     + "(empresa_id,nome,unidade_medida,preco_venda,data_cadastro,imagem_path) "
                     + "VALUES (?,?,'UN',10,CURRENT_TIMESTAMP,?) RETURNING id")) {
            s.setLong(1, empresaId); s.setString(2, nome); s.setString(3, path);
            try (ResultSet r = s.executeQuery()) { r.next(); return r.getLong(1); }
        }
    }

    private void atualizarImagemLegada(long empresaId, long produtoId, String path) throws Exception {
        try (var c = DriverManager.getConnection(urlComSchema(), USER, PASSWORD);
             var s = c.prepareStatement("UPDATE produtos SET imagem_path=? WHERE id=? AND empresa_id=?")) {
            s.setString(1, path); s.setLong(2, produtoId); s.setLong(3, empresaId);
            assertThat(s.executeUpdate()).isEqualTo(1);
        }
    }

    private void inserirImagem(long empresaId, long produtoId, int posicao, String path) throws Exception {
        try (var c = DriverManager.getConnection(urlComSchema(), USER, PASSWORD);
             var s = c.prepareStatement("INSERT INTO produto_imagem (empresa_id,produto_id,posicao,objeto_path) "
                     + "VALUES (?,?,?,?)")) {
            s.setLong(1, empresaId); s.setLong(2, produtoId); s.setInt(3, posicao); s.setString(4, path);
            s.executeUpdate();
        }
    }

    private void inserirConcorrente(long empresaId, long produtoId, int posicao,
                                    CountDownLatch inserido, CountDownLatch liberarCommit) throws Exception {
        try (var c = DriverManager.getConnection(urlComSchema(), USER, PASSWORD)) {
            c.setAutoCommit(false);
            try (var s = c.prepareStatement("INSERT INTO produto_imagem (empresa_id,produto_id,posicao,objeto_path) "
                    + "VALUES (?,?,?,?)")) {
                s.setLong(1, empresaId); s.setLong(2, produtoId); s.setInt(3, posicao);
                s.setString(4, caminho(empresaId, produtoId)); s.executeUpdate();
            }
            if (inserido != null) inserido.countDown();
            if (liberarCommit != null && !liberarCommit.await(5, TimeUnit.SECONDS)) {
                throw new AssertionError("commit concorrente não foi liberado");
            }
            c.commit();
        }
    }

    private String imagemNaPosicao(long empresaId, long produtoId, int posicao) throws Exception {
        try (var c = DriverManager.getConnection(urlComSchema(), USER, PASSWORD);
             var s = c.prepareStatement("SELECT objeto_path FROM produto_imagem "
                     + "WHERE empresa_id=? AND produto_id=? AND posicao=?")) {
            s.setLong(1, empresaId); s.setLong(2, produtoId); s.setInt(3, posicao);
            try (ResultSet r = s.executeQuery()) { return r.next() ? r.getString(1) : null; }
        }
    }

    private String imagemLegada(long empresaId, long produtoId) throws Exception {
        try (var c = DriverManager.getConnection(urlComSchema(), USER, PASSWORD);
             var s = c.prepareStatement("SELECT imagem_path FROM produtos WHERE id=? AND empresa_id=?")) {
            s.setLong(1, produtoId); s.setLong(2, empresaId);
            try (ResultSet r = s.executeQuery()) { r.next(); return r.getString(1); }
        }
    }

    private long contagemGaleria(long empresaId, long produtoId) throws Exception {
        try (var c = DriverManager.getConnection(urlComSchema(), USER, PASSWORD);
             var s = c.prepareStatement("SELECT count(*) FROM produto_imagem WHERE empresa_id=? AND produto_id=?")) {
            s.setLong(1, empresaId); s.setLong(2, produtoId);
            try (ResultSet r = s.executeQuery()) { r.next(); return r.getLong(1); }
        }
    }

    private String caminho(long empresaId, long produtoId) {
        return "empresas/" + empresaId + "/produtos/" + produtoId + "/" + UUID.randomUUID() + ".webp";
    }

    private static String urlComSchema() {
        return URL + (URL.contains("?") ? "&" : "?") + "currentSchema=" + SCHEMA;
    }

    @AfterAll static void limparSchema() throws Exception {
        try (var c = DriverManager.getConnection(URL, USER, PASSWORD); var s = c.createStatement()) {
            s.execute("DROP SCHEMA IF EXISTS " + SCHEMA + " CASCADE");
        }
    }
}
