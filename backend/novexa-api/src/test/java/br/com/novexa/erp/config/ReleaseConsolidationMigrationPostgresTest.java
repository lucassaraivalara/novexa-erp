package br.com.novexa.erp.config;

import org.flywaydb.core.Flyway;
import org.flywaydb.core.api.MigrationVersion;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledIfSystemProperty;
import java.sql.DriverManager;
import java.util.UUID;
import static org.assertj.core.api.Assertions.assertThat;

@EnabledIfSystemProperty(named = "novexa.test.production.jdbc-url", matches = "jdbc:postgresql:.*")
class ReleaseConsolidationMigrationPostgresTest {
    @Test void atualizaV83ParaV85SemReescreverHistorico() throws Exception {
        String url = System.getProperty("novexa.test.production.jdbc-url");
        if (!url.matches("jdbc:postgresql://(127\\.0\\.0\\.1|localhost):[0-9]+/.*"))
            throw new IllegalStateException("Somente PostgreSQL descartável local.");
        String user = System.getProperty("novexa.test.production.jdbc-user");
        String password = System.getProperty("novexa.test.production.jdbc-password");
        String schema = "consolidation_" + UUID.randomUUID().toString().replace("-", "");
        try {
            var baseline = Flyway.configure().dataSource(url, user, password).schemas(schema)
                    .defaultSchema(schema).target("83").cleanDisabled(true).load();
            baseline.migrate();
            var original = java.util.Arrays.stream(baseline.info().applied())
                    .filter(migration -> migration.getVersion() != null).toList();
            assertThat(original).hasSize(75);
            var candidate = Flyway.configure().dataSource(url, user, password).schemas(schema)
                    .defaultSchema(schema).target(MigrationVersion.fromVersion("85")).cleanDisabled(true).load();
            assertThat(candidate.migrate().migrationsExecuted).isEqualTo(2);
            candidate.validate();
            assertThat(candidate.info().current().getVersion().getVersion()).isEqualTo("85");
            var applied = java.util.Arrays.stream(candidate.info().applied())
                    .filter(migration -> migration.getVersion() != null).toList();
            assertThat(applied).hasSize(77);
            for (int i = 0; i < original.size(); i++) {
                assertThat(applied.get(i).getChecksum()).isEqualTo(original.get(i).getChecksum());
                assertThat(applied.get(i).getVersion()).isEqualTo(original.get(i).getVersion());
            }
        } finally {
            try (var connection = DriverManager.getConnection(url, user, password);
                 var statement = connection.createStatement()) {
                statement.execute("DROP SCHEMA IF EXISTS " + schema + " CASCADE");
            }
        }
    }
}
