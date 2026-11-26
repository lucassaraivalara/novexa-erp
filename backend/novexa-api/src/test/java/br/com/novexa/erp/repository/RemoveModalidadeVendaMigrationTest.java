package br.com.novexa.erp.repository;

import org.flywaydb.core.Flyway;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.file.Files;
import java.nio.file.Path;
import java.sql.DriverManager;

import static org.assertj.core.api.Assertions.assertThat;

class RemoveModalidadeVendaMigrationTest {
    @TempDir Path migrations;

    @Test void upgradeV78A79RemoveSomenteColunaObsoletaEPreservaDadosDoProduto() throws Exception {
        var url = "jdbc:h2:mem:remove_modalidade;MODE=PostgreSQL;DB_CLOSE_DELAY=-1";
        try (var conexao = DriverManager.getConnection(url, "sa", ""); var sql = conexao.createStatement()) {
            sql.execute("create table produtos(id bigint primary key, unidade_medida varchar(10) not null, preco_venda numeric(19,2), estoque_atual numeric(19,3), modalidade_venda varchar(20), constraint ck_produto_modalidade_venda check (modalidade_venda in ('INTEIRA','FRACIONADA')))");
            sql.execute("insert into produtos values(1, 'UN', 8.00, 4.250, 'FRACIONADA')");
            Files.copy(Path.of("src/main/resources/db/migration/V79__remove_modalidade_venda_produto.sql"), migrations.resolve("V79__remove_modalidade_venda_produto.sql"));
            var flyway = Flyway.configure().dataSource(url, "sa", "").baselineOnMigrate(true)
                    .baselineVersion("78").locations("filesystem:" + migrations).load();
            assertThat(flyway.migrate().migrationsExecuted).isEqualTo(1);
            flyway.validate();
            try (var resultado = sql.executeQuery("select unidade_medida, preco_venda, estoque_atual from produtos where id=1")) {
                assertThat(resultado.next()).isTrue();
                assertThat(resultado.getString("unidade_medida")).isEqualTo("UN");
                assertThat(resultado.getBigDecimal("preco_venda")).isEqualByComparingTo("8.00");
                assertThat(resultado.getBigDecimal("estoque_atual")).isEqualByComparingTo("4.250");
            }
            try (var colunas = conexao.getMetaData().getColumns(null, null, "PRODUTOS", "MODALIDADE_VENDA")) {
                assertThat(colunas.next()).isFalse();
            }
        }
    }
}
