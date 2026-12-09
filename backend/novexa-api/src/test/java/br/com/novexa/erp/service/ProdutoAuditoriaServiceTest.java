package br.com.novexa.erp.service;

import br.com.novexa.erp.entity.EmpresaEntity;
import br.com.novexa.erp.entity.ProdutoEntity;
import br.com.novexa.erp.repository.ProdutoAuditoriaRepository;
import br.com.novexa.erp.storage.ArquivoStorageService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.orm.jpa.DataJpaTest;
import org.springframework.context.annotation.Import;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionTemplate;

import java.math.BigDecimal;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.when;

@DataJpaTest(properties = {
        "spring.datasource.url=jdbc:h2:mem:auditoria1;MODE=PostgreSQL;DB_CLOSE_DELAY=-1;LOCK_TIMEOUT=10000",
        "spring.datasource.username=sa", "spring.datasource.password=",
        "spring.datasource.driver-class-name=org.h2.Driver",
        "spring.jpa.hibernate.ddl-auto=create-drop",
        "spring.jpa.open-in-view=false", "spring.jpa.show-sql=false",
        "spring.flyway.enabled=false"
})
@Import(ProdutoService.class)
@ActiveProfiles("test")
class ProdutoAuditoriaServiceTest {
    @org.springframework.test.context.bean.override.mockito.MockitoBean EmpresaService empresaService;
    @org.springframework.test.context.bean.override.mockito.MockitoBean ArquivoStorageService arquivoStorageService;
    @org.springframework.test.context.bean.override.mockito.MockitoBean ComposicaoProdutoService composicaoProdutoService;
    @org.springframework.test.context.bean.override.mockito.MockitoBean ProdutoImagemLimpezaService limpezaImagens;
    @org.springframework.test.context.bean.override.mockito.MockitoBean MovimentacaoEstoqueService movimentacaoEstoque;
    @Autowired ProdutoService produtoService;
    @Autowired ProdutoAuditoriaRepository auditoria;
    @Autowired br.com.novexa.erp.repository.ProdutoRepository produtos;
    @Autowired br.com.novexa.erp.repository.UsuarioRepository usuarios;
    @Autowired JdbcTemplate jdbc;
    @Autowired PlatformTransactionManager transactionManager;

    @BeforeEach
    void preparar() {
        jdbc.update("delete from produto_auditoria where produto_id = 7001");
        jdbc.update("delete from produtos where id = 7001");
        jdbc.update("delete from usuario where id = 7001");
        jdbc.update("delete from empresas where id = 7001");
        jdbc.update("insert into empresas(id,razao_social,modo_recebimento_financeiro,modo_conferencia_fechamento,exigir_valores_informados_no_fechamento,permitir_venda_estoque_negativo) values (7001,'Auditoria','CONTROLADO','POR_FORMA_PAGAMENTO',true,false)");
        jdbc.update("insert into usuario(id,empresa_id,nome_usuario,perfil,ativo) values (7001,7001,'Operador Auditoria','ADMIN',true)");
        jdbc.update("insert into produtos(id,empresa_id,nome,unidade_medida,preco_custo,preco_venda,estoque_atual,estoque_minimo,controla_estoque,composto,composicao_versao,ativo,classificacao_online,data_cadastro) values (7001,7001,'Produto Auditoria','UN',1,10,0,0,true,false,0,true,'AUTOMATICA',CURRENT_TIMESTAMP)");

        EmpresaEntity empresa = new EmpresaEntity();
        empresa.setId(7001L);
        empresa.setAtivo(true);
        when(empresaService.buscarPorId(7001L)).thenReturn(empresa);
    }

    private ProdutoEntity dadosAlterados(Boolean controlaEstoque, Boolean ativo) {
        ProdutoEntity dados = new ProdutoEntity();
        dados.setNome("Produto Auditoria");
        dados.setUnidadeMedida("UN");
        dados.setPrecoCusto(new BigDecimal("1.00"));
        dados.setPrecoVenda(new BigDecimal("10.00"));
        dados.setEstoqueMinimo(BigDecimal.ZERO);
        dados.setControlaEstoque(controlaEstoque);
        dados.setAtivo(ativo);
        return dados;
    }

    @Test
    void alteracoesCriticasGeramRegistroComAutoriaValoresEData() {
        produtoService.atualizar(7001L, dadosAlterados(false, false), 7001L, null, false, null, 7001L);

        var registros = auditoria.findByEmpresaIdAndProdutoIdOrderByDataHoraDescIdDesc(7001L, 7001L);
        assertThat(registros).hasSize(2);
        assertThat(registros).allSatisfy(r -> {
            assertThat(r.usuario.getId()).isEqualTo(7001L);
            assertThat(r.dataHora).isNotNull();
            assertThat(r.empresa.getId()).isEqualTo(7001L);
        });
        assertThat(registros).anySatisfy(r -> {
            assertThat(r.campo).isEqualTo("controla_estoque");
            assertThat(r.valorAnterior).isEqualTo("true");
            assertThat(r.valorNovo).isEqualTo("false");
        });
        assertThat(registros).anySatisfy(r -> {
            assertThat(r.campo).isEqualTo("ativo");
            assertThat(r.valorAnterior).isEqualTo("true");
            assertThat(r.valorNovo).isEqualTo("false");
        });
    }

    @Test
    void custoBrutoDeKitNaoViraEventoDePrecoCalculado() {
        jdbc.update("update produtos set composto = true where id = 7001");
        ProdutoEntity dados = dadosAlterados(true, true);
        dados.setPrecoCusto(new BigDecimal("2.00"));

        produtoService.atualizar(7001L, dados, 7001L, null, false, null, 7001L);

        assertThat(auditoria.findByEmpresaIdAndProdutoIdOrderByDataHoraDescIdDesc(7001L, 7001L))
                .noneMatch(r -> "preco_custo".equals(r.campo));
    }

    @Test
    void inativacaoRegistraAutoriaUmaVezEPreservaProduto() {
        produtoService.inativar(7001L, 7001L, 7001L);
        produtoService.inativar(7001L, 7001L, 7001L);
        assertThat(auditoria.findByEmpresaIdAndProdutoIdOrderByDataHoraDescIdDesc(7001L,7001L))
            .singleElement().satisfies(r -> {
                assertThat(r.campo).isEqualTo("ativo");
                assertThat(r.valorAnterior).isEqualTo("true");
                assertThat(r.valorNovo).isEqualTo("false");
                assertThat(r.usuario.getId()).isEqualTo(7001L);
                assertThat(r.dataHora).isNotNull();
            });
        assertThat(jdbc.queryForObject("select count(*) from produtos where id=7001 and not ativo",Integer.class)).isEqualTo(1);
    }

    @Test
    void atualizacaoSemMudancaNaoGeraAuditoria() {
        produtoService.atualizar(7001L, dadosAlterados(true, true), 7001L, null, false, null, 7001L);

        assertThat(auditoria.findByEmpresaIdAndProdutoIdOrderByDataHoraDescIdDesc(7001L, 7001L)).isEmpty();
    }

    @Test
    void chamadaInternaSemUsuarioNaoGeraAuditoria() {
        produtoService.atualizar(7001L, dadosAlterados(false, false), 7001L, null, false, null);

        assertThat(auditoria.findByEmpresaIdAndProdutoIdOrderByDataHoraDescIdDesc(7001L, 7001L)).isEmpty();
        // O cadastro continua funcionando normalmente sem autoria de auditoria.
        assertThat(jdbc.queryForObject("select controla_estoque from produtos where id=7001", Boolean.class)).isFalse();
    }

    @Test
    void alteracoesSimultaneasDeCustoEVendaRegistramValoresOrigemEPercentual() {
        ProdutoEntity dados = dadosAlterados(true, true);
        dados.setPrecoCusto(new BigDecimal("1.25"));
        dados.setPrecoVenda(new BigDecimal("12.50"));

        produtoService.atualizar(7001L, dados, 7001L, null, false, null, 7001L);

        var resposta = produtoService.consultarHistoricoPrecos(7001L, 7001L, "TODOS", 0, 10);
        assertThat(resposta.precoCustoAtual()).isEqualByComparingTo("1.25");
        assertThat(resposta.precoVendaAtual()).isEqualByComparingTo("12.50");
        assertThat(resposta.ultimaAlteracaoEm()).isNotNull();
        assertThat(resposta.historico().totalItems()).isEqualTo(2);
        assertThat(resposta.historico().items()).anySatisfy(item -> {
            assertThat(item.tipo()).isEqualTo("CUSTO");
            assertThat(item.valorAnterior()).isEqualByComparingTo("1.00");
            assertThat(item.valorNovo()).isEqualByComparingTo("1.25");
            assertThat(item.variacaoPercentual()).isEqualByComparingTo("25.0000");
            assertThat(item.usuario()).isEqualTo("Operador Auditoria");
            assertThat(item.origem()).isEqualTo("CADASTRO_PRODUTO");
        });
        assertThat(resposta.historico().items()).anySatisfy(item -> {
            assertThat(item.tipo()).isEqualTo("VENDA");
            assertThat(item.valorAnterior()).isEqualByComparingTo("10.00");
            assertThat(item.valorNovo()).isEqualByComparingTo("12.50");
            assertThat(item.variacaoPercentual()).isEqualByComparingTo("25.0000");
        });
    }

    @Test
    void representacoesDecimaisEquivalentesNaoCriamEventos() {
        ProdutoEntity dados = dadosAlterados(true, true);
        dados.setPrecoCusto(new BigDecimal("1.0"));
        dados.setPrecoVenda(new BigDecimal("10.00"));

        produtoService.atualizar(7001L, dados, 7001L, null, false, null, 7001L);

        assertThat(auditoria.findByEmpresaIdAndProdutoIdOrderByDataHoraDescIdDesc(7001L, 7001L)).isEmpty();
    }

    @Test
    void custoAnteriorZeroGeraEventoSemPercentual() {
        jdbc.update("update produtos set preco_custo = 0 where id = 7001");
        ProdutoEntity dados = dadosAlterados(true, true);
        dados.setPrecoCusto(new BigDecimal("1.25"));

        produtoService.atualizar(7001L, dados, 7001L, null, false, null, 7001L);

        var resposta = produtoService.consultarHistoricoPrecos(7001L, 7001L, "CUSTO", 0, 10);
        assertThat(resposta.historico().items()).singleElement().satisfies(item -> {
            assertThat(item.valorAnterior()).isEqualByComparingTo(BigDecimal.ZERO);
            assertThat(item.valorNovo()).isEqualByComparingTo("1.25");
            assertThat(item.variacaoPercentual()).isNull();
        });
    }

    @Test
    void consultaIgnoraAuditoriaLegadaSemOrigemEAplicaPaginacaoEFiltro() {
        var produto = produtos.findByIdAndEmpresaId(7001L, 7001L).orElseThrow();
        var usuario = usuarios.findByIdAndEmpresaId(7001L, 7001L).orElseThrow();
        for (int i = 0; i < 12; i++) {
            ProdutoEntity dados = dadosAlterados(true, true);
            dados.setPrecoVenda(BigDecimal.valueOf(11L + i));
            produtoService.atualizar(7001L, dados, 7001L, null, false, null, 7001L);
        }
        var legado = new br.com.novexa.erp.entity.ProdutoAuditoriaEntity();
        legado.empresa = produto.getEmpresa();
        legado.produto = produto;
        legado.usuario = usuario;
        legado.campo = "preco_custo";
        legado.valorAnterior = "1.00";
        legado.valorNovo = "2.00";
        legado.dataHora = br.com.novexa.erp.time.TempoNovexa.agora();
        auditoria.save(legado);

        var primeira = produtoService.consultarHistoricoPrecos(7001L, 7001L, "VENDA", 0, 10);
        var segunda = produtoService.consultarHistoricoPrecos(7001L, 7001L, "VENDA", 1, 10);
        var custo = produtoService.consultarHistoricoPrecos(7001L, 7001L, "CUSTO", 0, 10);

        assertThat(primeira.historico().items()).hasSize(10);
        assertThat(primeira.historico().totalItems()).isEqualTo(12);
        assertThat(primeira.historico().totalPages()).isEqualTo(2);
        assertThat(segunda.historico().items()).hasSize(2);
        assertThat(segunda.historico().totalItems()).isEqualTo(12);
        assertThat(custo.historico().items()).isEmpty();
        assertThat(custo.ultimaAlteracaoEm()).isNotNull();
    }

    @Test
    void consultaDeOutroTenantNaoExpõeProdutoNemPrecos() {
        org.assertj.core.api.Assertions.assertThatThrownBy(() ->
                produtoService.consultarHistoricoPrecos(7001L, 7002L, "TODOS", 0, 10))
                .isInstanceOf(br.com.novexa.erp.exception.ProdutoNotFoundException.class);
    }

    @Test
    @Transactional(propagation = Propagation.NOT_SUPPORTED)
    void rollbackDaAtualizacaoRemoveOEventoDePreco() {
        TransactionTemplate tx = new TransactionTemplate(transactionManager);
        tx.executeWithoutResult(status -> {
            ProdutoEntity dados = dadosAlterados(true, true);
            dados.setPrecoCusto(new BigDecimal("3.00"));
            produtoService.atualizar(7001L, dados, 7001L, null, false, null, 7001L);
            status.setRollbackOnly();
        });

        assertThat(auditoria.findByEmpresaIdAndProdutoIdOrderByDataHoraDescIdDesc(7001L, 7001L)).isEmpty();
        assertThat(jdbc.queryForObject("select preco_custo from produtos where id=7001", BigDecimal.class))
                .isEqualByComparingTo("1.00");
    }

    @Test
    @Transactional(propagation = Propagation.NOT_SUPPORTED)
    void atualizacoesConcorrentesSaoSerializadasENaoPerdemEventos() throws Exception {
        var executor = Executors.newFixedThreadPool(2);
        var primeiraGravada = new CountDownLatch(1);
        var liberarPrimeira = new CountDownLatch(1);
        var segundaIniciada = new CountDownLatch(1);
        var tx = new TransactionTemplate(transactionManager);
        try {
            var primeira = executor.submit(() -> tx.execute(status -> {
                ProdutoEntity dados = dadosAlterados(true, true);
                dados.setPrecoCusto(new BigDecimal("2.00"));
                produtoService.atualizar(7001L, dados, 7001L, null, false, null, 7001L);
                primeiraGravada.countDown();
                aguardar(liberarPrimeira);
                return null;
            }));
            assertThat(primeiraGravada.await(5, TimeUnit.SECONDS)).isTrue();
            var segunda = executor.submit(() -> tx.execute(status -> {
                segundaIniciada.countDown();
                ProdutoEntity dados = dadosAlterados(true, true);
                dados.setPrecoCusto(new BigDecimal("3.00"));
                produtoService.atualizar(7001L, dados, 7001L, null, false, null, 7001L);
                return null;
            }));
            assertThat(segundaIniciada.await(5, TimeUnit.SECONDS)).isTrue();
            Thread.sleep(100);
            liberarPrimeira.countDown();
            primeira.get(10, TimeUnit.SECONDS);
            segunda.get(10, TimeUnit.SECONDS);
        } finally {
            liberarPrimeira.countDown();
            executor.shutdownNow();
        }

        var eventos = auditoria.findByEmpresaIdAndProdutoIdOrderByDataHoraDescIdDesc(7001L, 7001L).stream()
                .filter(registro -> registro.campo.equals("preco_custo"))
                .toList();
        assertThat(eventos).hasSize(2);
        assertThat(eventos).extracting(registro -> registro.valorAnterior + "->" + registro.valorNovo)
                .containsExactly("2.00->3.00", "1.00->2.00");
    }

    private static void aguardar(CountDownLatch latch) {
        try {
            if (!latch.await(5, TimeUnit.SECONDS)) throw new IllegalStateException("Tempo de espera excedido.");
        } catch (InterruptedException ex) {
            Thread.currentThread().interrupt();
            throw new IllegalStateException("Thread interrompida.", ex);
        }
    }
}
