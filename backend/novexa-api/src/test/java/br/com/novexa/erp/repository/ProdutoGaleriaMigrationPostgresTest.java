package br.com.novexa.erp.repository;

import org.flywaydb.core.Flyway;
import org.flywaydb.core.api.MigrationVersion;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledIfSystemProperty;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;
import java.sql.Statement;
import java.time.LocalDateTime;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@EnabledIfSystemProperty(named = "novexa.test.produto-galeria.jdbc-url", matches = "jdbc:postgresql:.*")
class ProdutoGaleriaMigrationPostgresTest {
    @Test
    void v86BackfillaReferenciaSemCopiarObjetoEImpoeIntegridadeDaGaleria() throws Exception {
        String url = System.getProperty("novexa.test.produto-galeria.jdbc-url");
        if (!url.matches("jdbc:postgresql://(127\\.0\\.0\\.1|localhost):[0-9]+/novexa_prod_img_001_test")) {
            throw new IllegalStateException("Use somente o banco local descartável novexa_prod_img_001_test.");
        }
        String user = System.getProperty("novexa.test.produto-galeria.username", "novexa_test");
        String password = System.getProperty("novexa.test.produto-galeria.password", "");
        Flyway.configure().dataSource(url, user, password).target(MigrationVersion.fromVersion("85")).load().migrate();

        long empresaId;
        long produtoId;
        String path;
        try (Connection connection = DriverManager.getConnection(url, user, password)) {
            assertThat(connection.getMetaData().getDatabaseProductVersion()).startsWith("17.6");
            empresaId = inserirEmpresa(connection);
            produtoId = inserirProduto(connection, empresaId);
            path = "empresas/" + empresaId + "/produtos/" + produtoId
                    + "/00000000-0000-0000-0000-000000000001.webp";
            try (var update = connection.prepareStatement("update produtos set imagem_path = ? where id = ?")) {
                update.setString(1, path);
                update.setLong(2, produtoId);
                update.executeUpdate();
            }
        }

        Flyway.configure().dataSource(url, user, password).load().migrate();

        try (Connection connection = DriverManager.getConnection(url, user, password)) {
            try (var query = connection.prepareStatement("""
                    select empresa_id, produto_id, posicao, objeto_path, tamanho_bytes
                    from produto_imagem where objeto_path = ?
                    """)) {
                query.setString(1, path);
                try (var result = query.executeQuery()) {
                    assertThat(result.next()).isTrue();
                    assertThat(result.getLong("empresa_id")).isEqualTo(empresaId);
                    assertThat(result.getLong("produto_id")).isEqualTo(produtoId);
                    assertThat(result.getInt("posicao")).isZero();
                    assertThat(result.getObject("tamanho_bytes")).isNull();
                    assertThat(result.next()).isFalse();
                }
            }
            assertThat(caminhoLegado(connection, produtoId)).isEqualTo(path);

            // Um binario anterior ainda escreve a coluna legada, mas nao conhece a nova relacao.
            String caminhoEscritoPeloBinarioAntigo = basePath(empresaId, produtoId)
                    + "00000000-0000-0000-0000-000000000006.webp";
            try (var update = connection.prepareStatement("update produtos set imagem_path = ? where id = ?")) {
                update.setString(1, caminhoEscritoPeloBinarioAntigo);
                update.setLong(2, produtoId);
                update.executeUpdate();
            }
            assertThat(caminhoLegado(connection, produtoId)).isEqualTo(caminhoEscritoPeloBinarioAntigo);
            assertThat(caminhoGaleriaPrincipal(connection, empresaId, produtoId))
                    .isEqualTo(caminhoEscritoPeloBinarioAntigo);
            try (var restore = connection.prepareStatement("update produtos set imagem_path = ? where id = ?")) {
                restore.setString(1, path);
                restore.setLong(2, produtoId);
                restore.executeUpdate();
            }

            // Reexecutar o backfill idempotente não cria nova referência.
            try (Statement statement = connection.createStatement()) {
                statement.executeUpdate("""
                        INSERT INTO produto_imagem (empresa_id, produto_id, posicao, objeto_path)
                        SELECT p.empresa_id, p.id, 0, p.imagem_path
                          FROM produtos p
                         WHERE p.imagem_path IS NOT NULL AND btrim(p.imagem_path) <> ''
                           AND NOT EXISTS (SELECT 1 FROM produto_imagem pi
                               WHERE pi.empresa_id = p.empresa_id AND pi.produto_id = p.id AND pi.posicao = 0)
                        """);
            }
            assertThat(contarImagens(connection, empresaId, produtoId)).isEqualTo(1L);

            // A constraint trigger rejeita principal ausente/lacunas no commit.
            assertThatThrownBy(() -> executar(connection, "update produto_imagem set posicao = 1 where empresa_id = "
                    + empresaId + " and produto_id = " + produtoId)).isInstanceOf(SQLException.class);
            assertThat(posicaoPrincipal(connection, empresaId, produtoId)).isZero();

            String base = "empresas/" + empresaId + "/produtos/" + produtoId + "/";
            executar(connection, ("""
                    insert into produto_imagem (empresa_id, produto_id, posicao, objeto_path)
                    values (%d, %d, 1, '%s00000000-0000-0000-0000-000000000002.webp'),
                           (%d, %d, 2, '%s00000000-0000-0000-0000-000000000003.webp')
                    """).formatted(empresaId, produtoId, base, empresaId, produtoId, base));
            assertThat(contarImagens(connection, empresaId, produtoId)).isEqualTo(3L);
            assertThatThrownBy(() -> executar(connection, ("""
                    insert into produto_imagem (empresa_id, produto_id, posicao, objeto_path)
                    values (%d, %d, 3, '%s00000000-0000-0000-0000-000000000004.webp')
                    """).formatted(empresaId, produtoId, base))).isInstanceOf(SQLException.class);

            long outraEmpresa = inserirEmpresa(connection);
            assertThatThrownBy(() -> executar(connection, ("""
                    insert into produto_imagem (empresa_id, produto_id, posicao, objeto_path)
                    values (%d, %d, 1, '%s00000000-0000-0000-0000-000000000005.webp')
                    """).formatted(outraEmpresa, produtoId, base))).isInstanceOf(SQLException.class);
        }

        verificarLimiteComLockConcorrente(url, user, password, empresaId, produtoId, path.substring(0,
                path.lastIndexOf('/') + 1));
    }

    private void verificarLimiteComLockConcorrente(String url, String user, String password,
            long empresaId, long produtoId, String base) throws Exception {
        try (Connection connection = DriverManager.getConnection(url, user, password)) {
            executar(connection, "delete from produto_imagem where empresa_id = " + empresaId
                    + " and produto_id = " + produtoId + " and posicao = 2");
        }

        CountDownLatch primeiraTravada = new CountDownLatch(1);
        CountDownLatch liberarPrimeira = new CountDownLatch(1);
        CountDownLatch segundaTentando = new CountDownLatch(1);
        ExecutorService executor = Executors.newFixedThreadPool(2);
        try {
            var primeira = executor.submit(() -> anexarComLock(url, user, password, empresaId, produtoId,
                    base, primeiraTravada, liberarPrimeira, null));
            assertThat(primeiraTravada.await(5, TimeUnit.SECONDS)).isTrue();
            var segunda = executor.submit(() -> anexarComLock(url, user, password, empresaId, produtoId,
                    base, null, null, segundaTentando));
            assertThat(segundaTentando.await(5, TimeUnit.SECONDS)).isTrue();
            TimeUnit.MILLISECONDS.sleep(100);
            assertThat(segunda.isDone()).isFalse();
            liberarPrimeira.countDown();

            assertThat(primeira.get(10, TimeUnit.SECONDS)).isTrue();
            assertThat(segunda.get(10, TimeUnit.SECONDS)).isFalse();
            try (Connection connection = DriverManager.getConnection(url, user, password)) {
                assertThat(contarImagens(connection, empresaId, produtoId)).isEqualTo(3L);
            }
        } finally {
            liberarPrimeira.countDown();
            executor.shutdownNow();
        }
    }

    private boolean anexarComLock(String url, String user, String password, long empresaId, long produtoId,
            String base, CountDownLatch travada, CountDownLatch liberar, CountDownLatch tentando) throws Exception {
        try (Connection connection = DriverManager.getConnection(url, user, password)) {
            connection.setAutoCommit(false);
            if (tentando != null) tentando.countDown();
            try (var lock = connection.prepareStatement(
                    "select id from produtos where id = ? and empresa_id = ? for update")) {
                lock.setLong(1, produtoId);
                lock.setLong(2, empresaId);
                try (var result = lock.executeQuery()) {
                    if (!result.next()) throw new SQLException("Produto sintÃ©tico nÃ£o encontrado.");
                }
            }
            if (travada != null) {
                travada.countDown();
                if (!liberar.await(5, TimeUnit.SECONDS)) throw new SQLException("Timeout do teste concorrente.");
            }

            long total = contarImagens(connection, empresaId, produtoId);
            if (total >= 3) {
                connection.rollback();
                return false;
            }
            try (var insert = connection.prepareStatement("""
                    insert into produto_imagem (empresa_id, produto_id, posicao, objeto_path)
                    values (?, ?, ?, ?)
                    """)) {
                insert.setLong(1, empresaId);
                insert.setLong(2, produtoId);
                insert.setShort(3, (short) total);
                insert.setString(4, base + UUID.randomUUID() + ".webp");
                insert.executeUpdate();
            }
            connection.commit();
            return true;
        }
    }

    private long inserirEmpresa(Connection connection) throws SQLException {
        try (var insert = connection.prepareStatement(
                "insert into empresas(razao_social, cnpj, ativo) values (?, ?, true) returning id")) {
            insert.setString(1, "Empresa sintética " + UUID.randomUUID());
            insert.setString(2, String.format("%014d", Math.floorMod(UUID.randomUUID().getLeastSignificantBits(),
                    100000000000000L)));
            try (var result = insert.executeQuery()) { result.next(); return result.getLong(1); }
        }
    }

    private long inserirProduto(Connection connection, long empresaId) throws SQLException {
        try (var insert = connection.prepareStatement("""
                insert into produtos (empresa_id, codigo_interno, nome, unidade_medida, preco_venda, data_cadastro)
                values (?, ?, 'Produto sintético', 'UN', 1.00, ?)
                returning id
                """)) {
            insert.setLong(1, empresaId);
            insert.setString(2, "PROD-IMG-001-" + UUID.randomUUID());
            insert.setObject(3, LocalDateTime.now());
            try (var result = insert.executeQuery()) { result.next(); return result.getLong(1); }
        }
    }

    private String caminhoLegado(Connection connection, long produtoId) throws SQLException {
        try (var query = connection.prepareStatement("select imagem_path from produtos where id = ?")) {
            query.setLong(1, produtoId);
            try (var result = query.executeQuery()) { result.next(); return result.getString(1); }
        }
    }

    private String caminhoGaleriaPrincipal(Connection connection, long empresaId, long produtoId)
            throws SQLException {
        try (var query = connection.prepareStatement("""
                select objeto_path from produto_imagem
                where empresa_id = ? and produto_id = ? and posicao = 0
                """)) {
            query.setLong(1, empresaId);
            query.setLong(2, produtoId);
            try (var result = query.executeQuery()) { result.next(); return result.getString(1); }
        }
    }

    private String basePath(long empresaId, long produtoId) {
        return "empresas/" + empresaId + "/produtos/" + produtoId + "/";
    }

    private void executar(Connection connection, String sql) throws SQLException {
        try (Statement statement = connection.createStatement()) { statement.executeUpdate(sql); }
    }

    private long contarImagens(Connection connection, long empresaId, long produtoId) throws SQLException {
        try (var query = connection.prepareStatement(
                "select count(*) from produto_imagem where empresa_id = ? and produto_id = ?")) {
            query.setLong(1, empresaId);
            query.setLong(2, produtoId);
            try (var result = query.executeQuery()) { result.next(); return result.getLong(1); }
        }
    }

    private int posicaoPrincipal(Connection connection, long empresaId, long produtoId) throws SQLException {
        try (var query = connection.prepareStatement(
                "select posicao from produto_imagem where empresa_id = ? and produto_id = ?")) {
            query.setLong(1, empresaId);
            query.setLong(2, produtoId);
            try (var result = query.executeQuery()) { result.next(); return result.getInt(1); }
        }
    }
}
