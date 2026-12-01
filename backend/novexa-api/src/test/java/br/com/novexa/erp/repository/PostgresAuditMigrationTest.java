package br.com.novexa.erp.repository;

import org.flywaydb.core.Flyway;
import org.flywaydb.core.api.FlywayException;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledIfSystemProperty;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import java.nio.file.Files;
import java.nio.file.Path;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;
import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.*;

@EnabledIfSystemProperty(named = "novexa.test.audit.jdbc-url",
        matches = "jdbc:postgresql://127\\.0\\.0\\.1:[0-9]+/novexa_postgres_audit")
class PostgresAuditMigrationTest {
    static final String URL = System.getProperty("novexa.test.audit.jdbc-url");
    static final String CONSTRAINTS = "('fk_venda_usuario_empresa','fk_venda_cliente_empresa',"
            + "'fk_mov_estoque_produto_empresa','fk_mov_estoque_usuario_empresa','fk_lancamento_venda_empresa',"
            + "'fk_ajuste_lote_usuario_empresa','fk_produto_auditoria_produto_empresa','fk_produto_auditoria_usuario_empresa',"
            + "'fk_consumo_kit_movimento_empresa','fk_consumo_kit_reversao_empresa','fk_produto_revisor_empresa')";
    static final List<String> CRUZAMENTOS = List.of(
            "update vendas set usuario_id=2 where id=1",
            "update vendas set cliente_id=2 where id=1",
            "update movimentacoes_estoque set produto_id=2 where id=1",
            "update movimentacoes_estoque set usuario_id=2 where id=1",
            "update lancamentos_financeiros set venda_id=2 where id=1",
            "update ajustes_estoque_lote set usuario_id=2 where id=1",
            "update produto_auditoria set produto_id=2 where id=1",
            "update produto_auditoria set usuario_id=2 where id=1",
            "update consumos_kit_venda set movimento_id=2 where id=1",
            "update consumos_kit_venda set reversao_id=2 where id=1",
            "update produtos set classificacao_online_revisor_id=2 where id=1");

    @Test void bancoNovoAplicaCadeiaIntegraEValidaSemExecutarNovamente() throws Exception {
        try (var db = new Banco()) {
            assertThat(db.flyway(null).migrate().migrationsExecuted).isEqualTo(74);
            db.flyway(null).validate();
            assertThat(db.flyway(null).migrate().migrationsExecuted).isZero();
            assertThat(db.valor("select count(*) from pg_constraint where connamespace=current_schema()::regnamespace and conname in "
                    + CONSTRAINTS + " and convalidated")).isEqualTo(11);
            assertThat(db.flyway(null).info().current().getVersion().toString()).isEqualTo("82");
        }
    }

    @Test void upgradeV81BloqueiaInsertEUpdateCruzadosEPreservaDadosValidos() throws Exception {
        try (var db = new Banco()) {
            db.flyway("81").migrate();
            db.fixture();
            // Reproduz a lacuna de V81 em transações revertidas, sem modificar os dados de referência.
            for (String sql : CRUZAMENTOS) {
                db.c.setAutoCommit(false);
                db.executar(sql);
                db.c.rollback();
                db.c.setAutoCommit(true);
            }
            assertThat(db.flyway(null).migrate().migrationsExecuted).isEqualTo(1);
            db.flyway(null).validate();
            for (String sql : CRUZAMENTOS) assertThatThrownBy(() -> db.executar(sql))
                    .isInstanceOf(SQLException.class).extracting(e -> ((SQLException)e).getSQLState()).isEqualTo("23503");
            for (String sql : List.of(
                    "insert into vendas(empresa_id,usuario_id,cliente_id,data_hora,status) values (1,2,1,now(),'ABERTA')",
                    "insert into vendas(empresa_id,usuario_id,cliente_id,data_hora,status) values (1,1,2,now(),'ABERTA')",
                    "insert into movimentacoes_estoque(empresa_id,produto_id,usuario_id,tipo,origem,quantidade,saldo_anterior,saldo_posterior,data_hora) values (1,2,1,'ENTRADA','AJUSTE',1,0,1,now())",
                    "insert into movimentacoes_estoque(empresa_id,produto_id,usuario_id,tipo,origem,quantidade,saldo_anterior,saldo_posterior,data_hora) values (1,1,2,'ENTRADA','AJUSTE',1,0,1,now())",
                    "insert into lancamentos_financeiros(empresa_id,venda_id,forma_pagamento,situacao,valor,data_hora) values (1,2,'DINHEIRO','RECEBIDO',10,now())")) {
                assertThatThrownBy(() -> db.executar(sql)).isInstanceOf(SQLException.class)
                        .extracting(e -> ((SQLException)e).getSQLState()).isEqualTo("23503");
            }
            assertThat(db.valor("select count(*) from vendas")).isEqualTo(2);
            assertThat(db.valor("select count(*) from movimentacoes_estoque")).isEqualTo(2);
            assertThat(db.valor("select valor from lancamentos_financeiros where id=1")).isEqualTo(10);
            db.executar("update vendas set cliente_id=null where id=1");
            db.executar("update vendas set cliente_id=1 where id=1");
        }
    }

    @ParameterizedTest @ValueSource(ints = {0, 1, 2, 3, 4, 5, 6, 7, 8, 9, 10})
    void legadoInvalidoAbortaV82AtomicamenteSemRepararDados(int caso) throws Exception {
        try (var db = new Banco()) {
            db.flyway("81").migrate();
            db.fixture();
            db.executar(CRUZAMENTOS.get(caso));
            assertThatThrownBy(() -> db.flyway(null).migrate()).isInstanceOf(FlywayException.class);
            assertThat(db.flyway(null).info().current().getVersion().toString()).isEqualTo("81");
            assertThat(db.valor("select count(*) from pg_constraint where connamespace=current_schema()::regnamespace and conname in "
                    + CONSTRAINTS)).isZero();
            assertThat(db.valor("select count(*) from pg_indexes where schemaname=current_schema() and indexname='idx_mov_estoque_empresa_produto_historico'")).isZero();
            assertThat(db.valor("select count(*) from vendas")).isEqualTo(2);
            String verificacao = switch (caso) {
                case 0 -> "select usuario_id from vendas where id=1";
                case 1 -> "select cliente_id from vendas where id=1";
                case 2 -> "select produto_id from movimentacoes_estoque where id=1";
                case 3 -> "select usuario_id from movimentacoes_estoque where id=1";
                case 4 -> "select venda_id from lancamentos_financeiros where id=1";
                case 5 -> "select usuario_id from ajustes_estoque_lote where id=1";
                case 6 -> "select produto_id from produto_auditoria where id=1";
                case 7 -> "select usuario_id from produto_auditoria where id=1";
                case 8 -> "select movimento_id from consumos_kit_venda where id=1";
                case 9 -> "select reversao_id from consumos_kit_venda where id=1";
                default -> "select classificacao_online_revisor_id from produtos where id=1";
            };
            assertThat(db.valor(verificacao)).isEqualTo(2);
        }
    }

    @Test void planoDoHistoricoAntesEDepoisComMesmosDadosEEstatisticas() throws Exception {
        try (var db = new Banco()) {
            db.flyway("81").migrate();
            db.fixture();
            db.executar("""
                    insert into movimentacoes_estoque(empresa_id,produto_id,usuario_id,tipo,origem,quantidade,saldo_anterior,saldo_posterior,data_hora)
                    select case when i between 10001 and 20000 then 2 else 1 end,
                           case when i<=10000 then 1 when i<=20000 then 2 else 3 end,
                           case when i between 10001 and 20000 then 2 else 1 end,
                           'ENTRADA','AJUSTE',1,0,1,
                           case when i<=10000 then timestamp '2026-01-01' else timestamp '2026-10-01' end
                               + (i%30)*interval '1 day'
                    from generate_series(3,200002) i
                    """);
            db.executar("analyze movimentacoes_estoque");
            var antes = db.planos();
            db.flyway(null).migrate();
            var depois = db.planos();
            assertThat(depois).contains("idx_mov_estoque_empresa_produto_historico");
            assertThat(depois).doesNotContain("\"Node Type\": \"Sort\"");
            Path pasta = Path.of("target/postgres-audit");
            Files.createDirectories(pasta);
            Files.writeString(pasta.resolve("stock-before.json"), antes);
            Files.writeString(pasta.resolve("stock-after.json"), depois);
            Files.writeString(pasta.resolve("stock-index-bytes.txt"), Long.toString(db.valor("select pg_relation_size('idx_mov_estoque_empresa_produto_historico')")));
            System.out.println("AUDIT planos: target/postgres-audit/stock-{before,after}.json; 200002 movimentos, 7 amostras aquecidas");
        }
    }

    @Test void timeoutDeLockAbortaMigrationSemEfeitosParciais() throws Exception {
        try (var db = new Banco(); var executor = java.util.concurrent.Executors.newSingleThreadExecutor()) {
            db.flyway("81").migrate();
            db.fixture();
            db.c.setAutoCommit(false);
            db.executar("lock table vendas in access exclusive mode");
            try {
                var tarefa = executor.submit(() -> db.flyway(null).migrate());
                assertThatThrownBy(() -> tarefa.get(20, java.util.concurrent.TimeUnit.SECONDS))
                        .isInstanceOf(java.util.concurrent.ExecutionException.class)
                        .hasStackTraceContaining("55P03");
            } finally {
                db.c.rollback();
                db.c.setAutoCommit(true);
            }
            assertThat(db.flyway(null).info().current().getVersion().toString()).isEqualTo("81");
            assertThat(db.valor("select count(*) from pg_constraint where connamespace=current_schema()::regnamespace and conname in " + CONSTRAINTS)).isZero();
        }
    }

    @Test void cascadeHistoricoExistenteENulabilidadeDoRevisorSaoPreservados() throws Exception {
        try (var db = new Banco()) {
            db.flyway(null).migrate();
            db.fixture();
            db.executar("update produtos set classificacao_online_revisor_id=null where id=1");
            db.executar("insert into produto_auditoria(empresa_id,produto_id,usuario_id,campo,valor_anterior,valor_novo,data_hora) values (1,3,1,'ATIVO','true','false',now())");
            db.executar("delete from consumos_kit_venda");
            db.executar("delete from componentes_produto");
            db.executar("delete from itens_venda");
            db.executar("delete from produtos where id=3");
            assertThat(db.valor("select count(*) from produto_auditoria where produto_id=3")).isZero();
            assertThat(db.valor("select count(*) from produto_auditoria where produto_id=1")).isEqualTo(1);
        }
    }

    @Test void diagnosticoReadOnlyExecutaSemAlterarDadosOuSchema() throws Exception {
        try (var db = new Banco()) {
            db.flyway(null).migrate();
            db.fixture();
            var resultado = new StringBuilder();
            try (var s = db.c.createStatement()) {
                boolean linhas = s.execute(Files.readString(Path.of("../../scripts/operacoes/auditoria_postgres_readonly.sql")));
                do {
                    if (linhas) try (var r = s.getResultSet()) {
                        int colunas = r.getMetaData().getColumnCount();
                        for (int i = 1; i <= colunas; i++) resultado.append(r.getMetaData().getColumnLabel(i)).append('\t');
                        resultado.append('\n');
                        while (r.next()) {
                            for (int i = 1; i <= colunas; i++) resultado.append(r.getString(i)).append('\t');
                            resultado.append('\n');
                        }
                        resultado.append('\n');
                    }
                    linhas = s.getMoreResults();
                } while (linhas || s.getUpdateCount() != -1);
            }
            assertThat(db.valor("select count(*) from vendas")).isEqualTo(2);
            assertThat(db.flyway(null).migrate().migrationsExecuted).isZero();
            Files.createDirectories(Path.of("target/postgres-audit"));
            Files.writeString(Path.of("target/postgres-audit/catalog.tsv"), resultado.toString().replace(db.schema, "audit_schema"));
        }
    }

    static class Banco implements AutoCloseable {
        final String schema = "audit_migration_" + UUID.randomUUID().toString().replace("-", "");
        final Connection c;
        Banco() throws SQLException {
            c = DriverManager.getConnection(URL, "audit_admin", "");
            executar("create schema " + schema);
            executar("set search_path to " + schema);
        }
        Flyway flyway(String target) {
            var config = Flyway.configure().dataSource(URL, "audit_admin", "").schemas(schema).defaultSchema(schema)
                    .locations("classpath:db/migration").cleanDisabled(true).outOfOrder(false);
            if (target != null) config.target(target);
            return config.load();
        }
        void executar(String sql) throws SQLException { try (var s = c.createStatement()) { s.execute(sql); } }
        long valor(String sql) throws SQLException {
            try (var s = c.createStatement(); var r = s.executeQuery(sql)) { r.next(); return r.getLong(1); }
        }
        void fixture() throws SQLException {
            executar("insert into empresas(id,razao_social,ativo) values (1,'Tenant A',true),(2,'Tenant B',true)");
            executar("insert into usuario(id,empresa_id,nome_usuario) values (1,1,'A'),(2,2,'B')");
            executar("insert into clientes(id,empresa_id,nome,tipo_pessoa,data_cadastro) values (1,1,'A','FISICA',now()),(2,2,'B','FISICA',now())");
            executar("insert into produtos(id,empresa_id,nome,unidade_medida,preco_venda,data_cadastro) values (1,1,'A','UN',10,now()),(2,2,'B','UN',10,now()),(3,1,'Kit','UN',10,now())");
            executar("insert into vendas(id,empresa_id,usuario_id,cliente_id,data_hora,status) values (1,1,1,1,now(),'ABERTA'),(2,2,2,2,now(),'ABERTA')");
            executar("insert into movimentacoes_estoque(id,empresa_id,produto_id,usuario_id,tipo,origem,quantidade,saldo_anterior,saldo_posterior,data_hora) values (1,1,1,1,'ENTRADA','AJUSTE',1,0,1,now()),(2,2,2,2,'ENTRADA','AJUSTE',1,0,1,now())");
            executar("insert into lancamentos_financeiros(id,empresa_id,venda_id,forma_pagamento,situacao,valor,data_hora) values (1,1,1,'DINHEIRO','RECEBIDO',10,now())");
            executar("insert into ajustes_estoque_lote(id,empresa_id,usuario_id,chave_requisicao,resumo_requisicao,motivo,data_hora) values (1,1,1,gen_random_uuid(),'fixture','Teste',now())");
            executar("insert into produto_auditoria(id,empresa_id,produto_id,usuario_id,campo,valor_anterior,valor_novo,data_hora) values (1,1,1,1,'ATIVO','true','false',now())");
            executar("update produtos set classificacao_online_revisor_id=1 where id=1");
            executar("insert into itens_venda(id,venda_id,produto_id,nome_produto,quantidade,preco_unitario,subtotal,ordem) values (1,1,3,'Kit',1,10,10,0)");
            executar("insert into componentes_produto(id,empresa_id,produto_id,versao,componente_id,quantidade,fator,unidade,unidade_estoque,nome_componente,usuario_id,data_criacao) values (1,1,3,1,1,1,1,'UN','UN','A',1,now())");
            executar("insert into consumos_kit_venda(id,empresa_id,venda_id,item_id,composicao_id,componente_id,nome,unidade,quantidade,custo_unitario,movimento_id) values (1,1,1,1,1,1,'A','UN',1,0,1)");
            for (String tabela : List.of("vendas", "movimentacoes_estoque", "lancamentos_financeiros", "produto_auditoria"))
                executar("select setval(pg_get_serial_sequence('" + tabela + "','id'),(select max(id) from " + tabela + "))");
        }
        String planos() throws SQLException {
            String sql = "explain (analyze,buffers,format json) select * from movimentacoes_estoque "
                    + "where empresa_id=1 and produto_id=1 order by data_hora desc,id desc limit 25";
            var planos = new java.util.ArrayList<String>();
            for (int i = 0; i < 8; i++) {
                try (var s = c.createStatement(); var r = s.executeQuery(sql)) {
                    r.next(); if (i > 0) planos.add(r.getString(1));
                }
            }
            return "[" + String.join(",", planos) + "]";
        }
        @Override public void close() throws SQLException {
            try { executar("drop schema " + schema + " cascade"); } finally { c.close(); }
        }
    }
}
