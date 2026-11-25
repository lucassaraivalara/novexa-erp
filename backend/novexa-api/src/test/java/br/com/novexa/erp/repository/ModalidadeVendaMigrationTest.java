package br.com.novexa.erp.repository;

import org.flywaydb.core.Flyway;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import java.nio.file.*;
import java.sql.DriverManager;
import static org.assertj.core.api.Assertions.*;

class ModalidadeVendaMigrationTest {
    @TempDir Path migrations;

    @Test void upgradePreservaLegadoESaldoEValidaDominio() throws Exception {
        var url = "jdbc:h2:mem:modalidade_migration;MODE=PostgreSQL;DB_CLOSE_DELAY=-1";
        try (var conexao = DriverManager.getConnection(url, "sa", ""); var sql = conexao.createStatement()) {
            sql.execute("create table produtos(id bigint primary key, estoque_atual numeric(19,3))");
            sql.execute("insert into produtos values(1, 1.250)");
            Files.copy(Path.of("src/main/resources/db/migration/V77__modalidade_venda_produto.sql"),
                    migrations.resolve("V77__modalidade_venda_produto.sql"));
            var flyway = Flyway.configure().dataSource(url, "sa", "").baselineOnMigrate(true)
                    .baselineVersion("76").locations("filesystem:" + migrations).load();
            assertThat(flyway.migrate().migrationsExecuted).isEqualTo(1);
            flyway.validate();
            try (var resultado = sql.executeQuery("select modalidade_venda, estoque_atual from produtos where id=1")) {
                assertThat(resultado.next()).isTrue();
                assertThat(resultado.getString(1)).isNull();
                assertThat(resultado.getBigDecimal(2)).isEqualByComparingTo("1.250");
            }
            sql.execute("update produtos set modalidade_venda='FRACIONADA' where id=1");
            sql.execute("update produtos set modalidade_venda='INTEIRA' where id=1");
            assertThatThrownBy(() -> sql.execute("update produtos set modalidade_venda='PESO' where id=1"))
                    .isInstanceOf(java.sql.SQLException.class);
        }
    }
}
