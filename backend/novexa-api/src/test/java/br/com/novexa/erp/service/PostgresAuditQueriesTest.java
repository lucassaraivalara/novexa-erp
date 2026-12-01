package br.com.novexa.erp.service;

import br.com.novexa.erp.dto.TransferenciaFinanceiraResponseDTO;
import br.com.novexa.erp.repository.TransferenciaFinanceiraRepository;
import jakarta.persistence.EntityManager;
import jakarta.persistence.EntityManagerFactory;
import org.hibernate.SessionFactory;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledIfSystemProperty;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.transaction.annotation.Transactional;

import java.sql.DriverManager;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

@EnabledIfSystemProperty(named = "novexa.test.audit.jdbc-url",
        matches = "jdbc:postgresql://127\\.0\\.0\\.1:[0-9]+/novexa_postgres_audit")
@SpringBootTest(properties = {
        "novexa.jwt.expiration-ms=600000", "novexa.jwt.secret=synthetic-audit-only-key-at-least-32-bytes",
        "spring.jpa.open-in-view=false", "spring.jpa.show-sql=false",
        "spring.jpa.properties.hibernate.generate_statistics=true",
        "spring.jpa.properties.hibernate.query.fail_on_pagination_over_collection_fetch=true",
        "logging.level.org.hibernate.engine.internal.StatisticalLoggingSessionEventListener=OFF",
        "novexa.scheduler.liquidacao-automatica.enabled=false"
})
@Transactional
class PostgresAuditQueriesTest {
    static final String URL = System.getProperty("novexa.test.audit.jdbc-url");
    static final String SCHEMA = "audit_queries_" + UUID.randomUUID().toString().replace("-", "");

    @DynamicPropertySource static void postgres(DynamicPropertyRegistry p) {
        p.add("spring.datasource.url", () -> URL + "?currentSchema=" + SCHEMA);
        p.add("spring.datasource.username", () -> "audit_admin");
        p.add("spring.datasource.password", () -> "");
        p.add("spring.datasource.driver-class-name", () -> "org.postgresql.Driver");
        p.add("spring.jpa.hibernate.ddl-auto", () -> "validate");
        p.add("spring.flyway.enabled", () -> "true");
        p.add("spring.flyway.schemas", () -> SCHEMA);
        p.add("spring.flyway.default-schema", () -> SCHEMA);
    }

    @Autowired JdbcTemplate jdbc;
    @Autowired EntityManager em;
    @Autowired EntityManagerFactory emf;
    @Autowired ClienteService clientes;
    @Autowired TransferenciaFinanceiraService transferencias;
    @Autowired TransferenciaFinanceiraRepository repository;

    @ParameterizedTest @ValueSource(ints = {10, 25, 100})
    void clientesPreservamColecoesETotalComOrcamentoPorPagina(int tamanho) {
        long empresa = empresa();
        long outra = empresa();
        for (int i = 0; i < 101; i++) {
            long cliente = jdbc.queryForObject("""
                    insert into clientes(empresa_id,nome,tipo_pessoa,ativo,data_cadastro)
                    values (?,?,'FISICA',true,now()) returning id
                    """, Long.class, empresa, "Cliente %03d".formatted(i));
            jdbc.update("""
                    insert into cliente_enderecos(cliente_id,ordem,logradouro,cidade,uf,principal,entrega)
                    values (?,0,'Rua sintética','Cidade','SP',true,true),
                           (?,1,'Rua secundária','Outra cidade','SP',false,false)
                    """, cliente, cliente);
            jdbc.update("insert into cliente_contatos(cliente_id,ordem,nome) values (?,0,'Contato sintético')", cliente);
        }
        jdbc.update("insert into clientes(empresa_id,nome,tipo_pessoa,ativo,data_cadastro) values (?,'Externo','FISICA',true,now())", outra);
        em.clear();
        var stats = emf.unwrap(SessionFactory.class).getStatistics();
        stats.clear();
        var pagina = clientes.listarPaginado(empresa, "todos", null, null, "nome,asc", 0, tamanho);
        long consultas = stats.getPrepareStatementCount();
        System.out.printf("AUDIT clientes size=%d sql=%d%n", tamanho, consultas);
        assertThat(pagina.totalItems()).isEqualTo(101);
        assertThat(pagina.items()).hasSize(tamanho).allSatisfy(c -> {
            assertThat(c.getEmpresaId()).isEqualTo(empresa);
            assertThat(c.getEnderecos()).hasSize(2);
            assertThat(c.getEnderecos().getFirst().getLogradouro()).isEqualTo("Rua sintética");
            assertThat(c.getContatos()).hasSize(1);
        });
        assertThat(pagina.items().getFirst().getNome()).isEqualTo("Cliente 000");
        assertThat(consultas).as("SQL por página de clientes").isLessThanOrEqualTo(5);
    }

    @ParameterizedTest @ValueSource(ints = {10, 25, 100})
    void transferenciasEquivalemAoDtoExistenteSemCarregarEntidadesPorLinha(int tamanho) {
        long empresa = empresa();
        long usuario = usuario(empresa, "Operador sintético");
        long estornador = usuario(empresa, "Estornador sintético");
        long externa = empresa();
        for (int i = 0; i < 101; i++) {
            long origem = conta(empresa, "Origem " + i);
            long destino = conta(empresa, "Destino " + i);
            jdbc.update("""
                    insert into transferencias_financeiras(empresa_id,conta_origem_id,conta_destino_id,
                    valor,data_movimento,usuario_id,status,chave_requisicao,data_criacao,
                    data_estorno,usuario_estorno_id,motivo_estorno)
                    values (?,?,?,10,date '2026-12-01',?,?,?,now(),?,?,?)
                    """, empresa, origem, destino, usuario, i == 0 ? "ESTORNADA" : "CONCLUIDA", UUID.randomUUID(),
                    i == 0 ? java.sql.Timestamp.valueOf("2026-12-01 12:00:00") : null,
                    i == 0 ? estornador : null, i == 0 ? "Motivo sintético" : null);
        }
        var esperado = repository.findByEmpresaIdOrderByDataMovimentoDescIdDesc(empresa).stream()
                .map(TransferenciaFinanceiraResponseDTO::de).toList().reversed();
        em.clear();
        var stats = emf.unwrap(SessionFactory.class).getStatistics();
        stats.clear();
        var pagina = transferencias.listarPagina(empresa, null, null, null, null, null, 0, tamanho, "id,asc");
        long consultas = stats.getPrepareStatementCount();
        System.out.printf("AUDIT transferencias size=%d sql=%d%n", tamanho, consultas);
        assertThat(pagina.totalItems()).isEqualTo(101);
        assertThat(pagina.items()).containsExactlyElementsOf(esperado.subList(0, tamanho));
        assertThat(pagina.items().getFirst().usuarioEstornoNome()).isEqualTo("Estornador sintético");
        assertThat(pagina.items().get(1).usuarioEstornoId()).isNull();
        assertThat(consultas).as("SQL por página de transferências").isEqualTo(2);
        assertThat(transferencias.listarPagina(externa, null, null, null, null, null, 0, tamanho, "id,asc").items()).isEmpty();
        var alvo = esperado.getFirst();
        var filtrado = transferencias.listarPagina(empresa, alvo.contaOrigemId(), alvo.contaDestinoId(),
                alvo.status(), alvo.dataMovimento(), alvo.dataMovimento(), 0, tamanho, "id,desc");
        assertThat(filtrado.items()).containsExactly(alvo);
    }

    @Test void paginaDeTransferenciasVaziaPreservaContrato() {
        assertThat(transferencias.listarPagina(empresa(), null, null, null, null, null, 0, 25, "id,asc").totalItems()).isZero();
    }

    long empresa() {
        return jdbc.queryForObject("insert into empresas(razao_social,ativo) values ('Empresa sintética',true) returning id", Long.class);
    }
    long usuario(long empresa, String nome) {
        return jdbc.queryForObject("insert into usuario(empresa_id,nome_usuario,ativo,perfil) values (?,?,true,'ADMIN') returning id", Long.class, empresa, nome);
    }
    long conta(long empresa, String nome) {
        return jdbc.queryForObject("""
                insert into contas_financeiras(empresa_id,nome,tipo,saldo_inicial,saldo_atual,ativo,data_criacao,data_atualizacao)
                values (?,?,'OUTROS',0,0,true,now(),now()) returning id
                """, Long.class, empresa, nome);
    }

    @org.junit.jupiter.api.AfterAll static void removerSchema() throws Exception {
        try (var c = DriverManager.getConnection(URL, "audit_admin", ""); var s = c.createStatement()) {
            s.execute("drop schema " + SCHEMA + " cascade");
        }
    }
}
