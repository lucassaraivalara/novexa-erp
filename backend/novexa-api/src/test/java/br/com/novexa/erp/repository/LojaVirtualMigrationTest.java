package br.com.novexa.erp.repository;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.flywaydb.core.Flyway;
import org.junit.jupiter.api.io.TempDir;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class LojaVirtualMigrationTest {

    @TempDir
    Path migrations;

    private Connection connection;
    private String url;

    @BeforeEach
    void setUp() throws Exception {
        url = "jdbc:h2:mem:loja_virtual_" + UUID.randomUUID() + ";MODE=PostgreSQL;DATABASE_TO_LOWER=TRUE";
        connection = DriverManager.getConnection(url, "sa", "");
        execute("CREATE TABLE empresas (id BIGINT PRIMARY KEY)");
        execute("""
                CREATE TABLE produtos (
                    id BIGINT PRIMARY KEY,
                    empresa_id BIGINT NOT NULL,
                    estoque_atual NUMERIC(19,3) NOT NULL,
                    CONSTRAINT uk_produto_id_empresa UNIQUE (id, empresa_id),
                    CONSTRAINT fk_produto_empresa FOREIGN KEY (empresa_id) REFERENCES empresas(id)
                )
                """);
        execute("INSERT INTO empresas (id) VALUES (1), (2)");
        execute("INSERT INTO produtos (id, empresa_id, estoque_atual) VALUES (10, 1, 7.500), (20, 2, 3.000)");
        Files.copy(Path.of("src/main/resources/db/migration/V76__lojas_virtuais_e_publicacoes.sql"),
                migrations.resolve("V76__lojas_virtuais_e_publicacoes.sql"));
        var flyway = Flyway.configure()
                .dataSource(url, "sa", "")
                .locations("filesystem:" + migrations)
                .baselineOnMigrate(true)
                .baselineVersion("75")
                .load();
        assertThat(flyway.migrate().migrationsExecuted).isEqualTo(1);
        flyway.validate();
    }

    @AfterEach
    void tearDown() throws SQLException {
        if (connection != null && !connection.isClosed()) {
            connection.close();
        }
    }

    @Test
    void criaMultiplasLojasNaEmpresaEProtegeUuidPublico() throws Exception {
        UUID publicId = UUID.randomUUID();
        execute(loja(1, publicId, "Site-Loja A"));
        execute(loja(1, UUID.randomUUID(), "Site-Loja B"));

        assertThat(count("SELECT count(*) FROM lojas_virtuais WHERE empresa_id = 1")).isEqualTo(2);
        assertThatThrownBy(() -> execute(loja(2, publicId, "Site-Loja duplicada")))
                .isInstanceOf(SQLException.class);
        assertThatThrownBy(() -> execute(loja(1, UUID.randomUUID(), "Shopify", "SHOPIFY")))
                .isInstanceOf(SQLException.class);
    }

    @Test
    void usaSiteLojaComoTipoPadrao() throws Exception {
        UUID publicId = UUID.randomUUID();
        execute("INSERT INTO lojas_virtuais (empresa_id, public_id, nome) VALUES (1, '"
                + publicId + "', 'Loja padrão')");

        assertThat(text("SELECT tipo_integracao FROM lojas_virtuais WHERE public_id = '" + publicId + "'"))
                .isEqualTo("SITE_LOJA");
    }

    @Test
    void restringeVinculosAoTenantEImpedeDuplicacaoPorLojaProduto() throws Exception {
        long loja1 = inserirLoja(1);
        long loja2 = inserirLoja(1);
        long lojaOutraEmpresa = inserirLoja(2);

        execute(publicacao(1, loja1, 10));
        execute(publicacao(1, loja2, 10));
        assertThat(count("SELECT count(*) FROM publicacao_produto_loja WHERE publicado = FALSE")).isEqualTo(2);
        assertThatThrownBy(() -> execute(publicacao(1, loja1, 10)))
                .isInstanceOf(SQLException.class);
        assertThatThrownBy(() -> execute(publicacao(1, loja1, 20)))
                .isInstanceOf(SQLException.class);
        assertThatThrownBy(() -> execute(publicacao(1, lojaOutraEmpresa, 10)))
                .isInstanceOf(SQLException.class);
        assertThat(count("SELECT count(*) FROM publicacao_produto_loja")).isEqualTo(2);
        assertThat(count("SELECT count(*) FROM produtos WHERE estoque_atual <> 7.500 AND id = 10")).isZero();
    }

    private long inserirLoja(long empresaId) throws Exception {
        execute(loja(empresaId, UUID.randomUUID(), "Loja " + empresaId));
        return count("SELECT max(id) FROM lojas_virtuais WHERE empresa_id = " + empresaId);
    }

    private String loja(long empresaId, UUID publicId, String nome) {
        return loja(empresaId, publicId, nome, "SITE_LOJA");
    }

    private String loja(long empresaId, UUID publicId, String nome, String tipo) {
        return "INSERT INTO lojas_virtuais (empresa_id, public_id, tipo_integracao, nome) VALUES ("
                + empresaId + ", '" + publicId + "', '" + tipo + "', '" + nome + "')";
    }

    private String publicacao(long empresaId, long lojaId, long produtoId) {
        return "INSERT INTO publicacao_produto_loja (empresa_id, loja_id, produto_id) VALUES ("
                + empresaId + ", " + lojaId + ", " + produtoId + ")";
    }

    private void execute(String sql) throws SQLException {
        try (var statement = connection.createStatement()) {
            statement.execute(sql);
        }
    }

    private long count(String sql) throws SQLException {
        try (var statement = connection.createStatement(); var result = statement.executeQuery(sql)) {
            result.next();
            return result.getLong(1);
        }
    }

    private String text(String sql) throws SQLException {
        try (var statement = connection.createStatement(); var result = statement.executeQuery(sql)) {
            result.next();
            return result.getString(1);
        }
    }
}
