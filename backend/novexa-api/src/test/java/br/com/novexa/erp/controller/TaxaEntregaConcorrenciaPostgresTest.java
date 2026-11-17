package br.com.novexa.erp.controller;

import org.junit.jupiter.api.*;
import org.junit.jupiter.api.condition.EnabledIfSystemProperty;
import org.springframework.test.context.*;
import org.springframework.test.context.jdbc.Sql;
import java.sql.DriverManager;
import java.util.*;
import java.util.concurrent.*;
import static org.assertj.core.api.Assertions.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@EnabledIfSystemProperty(named="novexa.test.taxa.jdbc-url", matches="jdbc:postgresql:.*")
@Sql(statements={"delete from formas_pagamento", "insert into formas_pagamento(id,descricao,tipo,ativo) values (1,'Dinheiro','DINHEIRO',true),(2,'PIX','PIX',true),(3,'Debito','DEBITO',true),(4,'Credito','CREDITO',true),(5,'Boleto','BOLETO',true),(6,'Transferencia','TRANSFERENCIA',true)", "alter sequence formas_pagamento_id_seq restart with 7"})
class TaxaEntregaConcorrenciaPostgresTest extends VendaHttpTest {
    private static final String URL=System.getProperty("novexa.test.taxa.jdbc-url");
    private static final String USER=System.getProperty("novexa.test.taxa.jdbc-user", "postgres");
    private static final String SCHEMA="taxa_concorrencia_"+UUID.randomUUID().toString().replace("-", "");
    @DynamicPropertySource static void postgres(DynamicPropertyRegistry p) {
        if (URL != null && !URL.contains("/novexa_release_010_20261116")) throw new IllegalArgumentException("Use somente o banco descartavel da release");
        p.add("spring.datasource.url",()->URL+"?currentSchema="+SCHEMA);
        p.add("spring.datasource.username",()->USER);
        p.add("spring.datasource.password",()->System.getenv("PGPASSWORD"));
        p.add("spring.datasource.driver-class-name",()->"org.postgresql.Driver");
        p.add("spring.jpa.hibernate.ddl-auto",()->"validate");
        p.add("spring.flyway.enabled",()->"true");
        p.add("spring.flyway.baseline-on-migrate",()->"false");
        p.add("spring.flyway.schemas",()->SCHEMA);
        p.add("spring.flyway.default-schema",()->SCHEMA);
    }
    @Test @Override void vendaConfirmaEntradaAntesDeFechamentoConcorrente() throws Exception { super.vendaConfirmaEntradaAntesDeFechamentoConcorrente(); }
    @Test @Override void fechamentoConcorrentePrimeiroImpedeEntradaNaSessaoFechada() throws Exception { super.fechamentoConcorrentePrimeiroImpedeEntradaNaSessaoFechada(); }
    @Test void taxaPositivaRetryConcorrenteECancelamentoPreservamSaldo() throws Exception {
        var config=configuracao(empresa,1,true);
        var pedido=new HashMap<String,Object>();
        pedido.put("chaveRequisicao",UUID.randomUUID());
        pedido.put("itens",List.of(Map.of("produtoId",produto.getId(),"quantidade",2,"precoUnitarioEsperado",10)));
        pedido.put("desconto",0); pedido.put("taxaEntrega",2.50);
        pedido.put("totalEsperado",22.50); pedido.put("valorRecebido",22.50);
        pedido.put("formaPagamento","DINHEIRO"); pedido.put("configuracaoFormaPagamentoId",config.getId());
        byte[] payload=json.writeValueAsBytes(pedido);
        var inicio=new CyclicBarrier(2);
        Callable<Long> enviar=()->{
            inicio.await(10,TimeUnit.SECONDS);
            var res=mvc.perform(post("/vendas").header("Authorization",authorization).contentType("application/json").content(payload)).andExpect(status().isCreated()).andReturn();
            return json.readTree(res.getResponse().getContentAsString()).get("id").asLong();
        };
        long id;
        try(var pool=Executors.newFixedThreadPool(2)) {
            var a=pool.submit(enviar); var b=pool.submit(enviar);
            id=a.get(20,TimeUnit.SECONDS); assertThat(b.get(20,TimeUnit.SECONDS)).isEqualTo(id);
        }
        assertThat(vendas.count()).isEqualTo(1); assertThat(pagamentos.count()).isEqualTo(1);
        assertThat(movimentosCaixa.count()).isEqualTo(1); assertThat(movimentos.count()).isEqualTo(1);
        assertThat(vendas.findById(id).orElseThrow().getTotal()).isEqualByComparingTo("22.50");
        assertThat(vendas.findById(id).orElseThrow().getTaxaEntrega()).isEqualByComparingTo("2.50");
        assertThat(produtos.findById(produto.getId()).orElseThrow().getEstoqueAtual()).isEqualByComparingTo("8");
        mvc.perform(post("/vendas/"+id+"/cancelar").header("Authorization",authorization)).andExpect(status().isOk());
        assertThat(produtos.findById(produto.getId()).orElseThrow().getEstoqueAtual()).isEqualByComparingTo("10");
        assertThat(jdbc.queryForObject("select sum(case when tipo='VENDA' then valor else -valor end) from movimentacoes_caixa",java.math.BigDecimal.class)).isEqualByComparingTo("0");
    }
    @AfterAll static void limparSchema() throws Exception {
        if(URL==null) return;
        try(var c=DriverManager.getConnection(URL,USER,System.getenv("PGPASSWORD"));var s=c.createStatement()) {
            s.execute("DROP SCHEMA IF EXISTS "+SCHEMA+" CASCADE");
        }
    }
}
