package br.com.novexa.erp.repository;

import org.flywaydb.core.Flyway;
import org.flywaydb.core.api.MigrationVersion;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledIfEnvironmentVariable;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;

import static org.assertj.core.api.Assertions.assertThat;

@EnabledIfEnvironmentVariable(named = "NOVEXA_PG_V80_IT", matches = "true")
class ProdutoImagemV80PostgresMigrationTest {
    @Test
    void aplicaV80SobreHistoricoV79EmPostgres176EConfirmaDurabilidadeDaFila() throws Exception {
        String url = required("NOVEXA_PG_V80_JDBC_URL");
        assertThat(url).matches("jdbc:postgresql://[^/]+/novexa_v80_qualification(?:\\?.*)?");
        String usuario = required("NOVEXA_PG_V80_USER");
        String senha = required("NOVEXA_PG_V80_PASSWORD");

        try (Connection conexao = conectar(url, usuario, senha)) {
            try (var consulta = conexao.createStatement().executeQuery("select version()")) {
                assertThat(consulta.next()).isTrue();
                assertThat(consulta.getString(1)).contains("PostgreSQL 17.6");
            }
            try (var comando = conexao.createStatement()) {
                comando.execute("""
                        create table produtos (
                            id bigint primary key,
                            imagem_path varchar(500),
                            modalidade_venda varchar(30)
                        )
                        """);
            }
        }

        // Representa o schema compatível imediatamente anterior à remoção de modalidade_venda.
        // O baseline em V78 evita reaplicar migrations históricas fora do escopo desta qualificação.
        Flyway flyway79 = flyway(url, usuario, senha, "79", true);
        flyway79.migrate();
        try (Connection conexao = conectar(url, usuario, senha)) {
            assertThat(ultimaVersaoAplicada(conexao)).isEqualTo("79");
            assertThat(contarColunas(conexao, "imagem_path")).isEqualTo(1);
            assertThat(contarColunas(conexao, "modalidade_venda")).isZero();
        }

        flyway(url, usuario, senha, "80", false).migrate();
        String chave = "empresas/990001/produtos/990002/00000000-0000-0000-0000-000000000001.webp";
        try (Connection conexao = conectar(url, usuario, senha);
             var inserir = conexao.prepareStatement("""
                     insert into produto_imagem_limpeza_pendente(empresa_id, produto_id, chave_objeto)
                     values (990001, 990002, ?)
                     """)) {
            inserir.setString(1, chave);
            assertThat(inserir.executeUpdate()).isEqualTo(1);
        }

        try (Connection conexao = conectar(url, usuario, senha);
             var consulta = conexao.prepareStatement("""
                     select tentativas, ultimo_erro
                     from produto_imagem_limpeza_pendente where chave_objeto = ?
                     """)) {
            consulta.setString(1, chave);
            try (var resultado = consulta.executeQuery()) {
                assertThat(resultado.next()).isTrue();
                assertThat(resultado.getInt("tentativas")).isZero();
                assertThat(resultado.getString("ultimo_erro")).isNull();
            }
        }

        try (Connection conexao = conectar(url, usuario, senha);
             var atualizar = conexao.prepareStatement("""
                     update produto_imagem_limpeza_pendente
                     set tentativas = 1, proxima_tentativa_em = CURRENT_TIMESTAMP + INTERVAL '1 minute',
                         ultimo_erro = 'OCI_HTTP_500'
                     where chave_objeto = ?
                     """)) {
            atualizar.setString(1, chave);
            assertThat(atualizar.executeUpdate()).isEqualTo(1);
        }
        try (Connection conexao = conectar(url, usuario, senha);
             var consulta = conexao.prepareStatement("""
                     select tentativas, ultimo_erro from produto_imagem_limpeza_pendente where chave_objeto = ?
                     """)) {
            consulta.setString(1, chave);
            try (var resultado = consulta.executeQuery()) {
                assertThat(resultado.next()).isTrue();
                assertThat(resultado.getInt("tentativas")).isEqualTo(1);
                assertThat(resultado.getString("ultimo_erro")).isEqualTo("OCI_HTTP_500");
            }
        }

        expectSqlState(() -> {
            try (Connection conexao = conectar(url, usuario, senha);
                 var inserir = conexao.prepareStatement("""
                         insert into produto_imagem_limpeza_pendente(empresa_id, produto_id, chave_objeto)
                         values (990001, 990002, ?)
                         """)) {
                inserir.setString(1, chave);
                inserir.executeUpdate();
            }
        }, "23505");
        expectSqlState(() -> {
            try (Connection conexao = conectar(url, usuario, senha);
                 var atualizar = conexao.prepareStatement("""
                         update produto_imagem_limpeza_pendente set tentativas = -1 where chave_objeto = ?
                         """)) {
                atualizar.setString(1, chave);
                atualizar.executeUpdate();
            }
        }, "23514");

        try (Connection conexao = conectar(url, usuario, senha)) {
            assertThat(ultimaVersaoAplicada(conexao)).isEqualTo("80");
        }
    }

    private Flyway flyway(String url, String usuario, String senha, String alvo, boolean criarBaselineV78) {
        return Flyway.configure()
                .dataSource(url, usuario, senha)
                .locations("classpath:db/migration")
                .validateOnMigrate(true)
                .baselineVersion(MigrationVersion.fromVersion("78"))
                .baselineOnMigrate(criarBaselineV78)
                .target(MigrationVersion.fromVersion(alvo))
                .load();
    }

    private Connection conectar(String url, String usuario, String senha) throws SQLException {
        return DriverManager.getConnection(url, usuario, senha);
    }

    private String ultimaVersaoAplicada(Connection conexao) throws SQLException {
        try (var consulta = conexao.createStatement().executeQuery(
                "select version from flyway_schema_history where success order by installed_rank desc limit 1")) {
            assertThat(consulta.next()).isTrue();
            return consulta.getString(1);
        }
    }

    private int contarColunas(Connection conexao, String coluna) throws SQLException {
        try (var consulta = conexao.prepareStatement("""
                select count(*) from information_schema.columns
                where table_schema = 'public' and table_name = 'produtos' and column_name = ?
                """)) {
            consulta.setString(1, coluna);
            try (var resultado = consulta.executeQuery()) {
                resultado.next();
                return resultado.getInt(1);
            }
        }
    }

    private void expectSqlState(SqlAction action, String estadoEsperado) throws Exception {
        SQLException erro = null;
        try {
            action.run();
        } catch (SQLException falha) {
            erro = falha;
        }
        assertThat((Object) erro).as("a constraint deve rejeitar a gravacao").isNotNull();
        assertThat(erro.getSQLState()).isEqualTo(estadoEsperado);
    }

    private String required(String nome) {
        String valor = System.getenv(nome);
        if (valor == null || valor.isBlank()) throw new IllegalStateException("Informe " + nome + ".");
        return valor;
    }

    @FunctionalInterface
    private interface SqlAction {
        void run() throws SQLException;
    }
}
