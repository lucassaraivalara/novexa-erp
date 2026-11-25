package br.com.novexa.erp.service;

import br.com.novexa.erp.dto.DevolucaoVendaRequestDTO;
import br.com.novexa.erp.dto.PagamentoVendaRequestDTO;
import br.com.novexa.erp.dto.VendaRequestDTO;
import br.com.novexa.erp.entity.*;
import br.com.novexa.erp.repository.*;
import br.com.novexa.erp.security.UsuarioAutenticado;
import jakarta.persistence.EntityManager;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.orm.jpa.DataJpaTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.HttpStatus;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionTemplate;
import org.springframework.web.server.ResponseStatusException;

import java.math.BigDecimal;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.TimeoutException;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@DataJpaTest(showSql = false, properties = {
        "spring.jpa.hibernate.ddl-auto=create-drop", "spring.flyway.enabled=false"
})
@Import({VendaService.class, ComposicaoProdutoService.class, MovimentacaoEstoqueService.class, PagamentoService.class,
        FormaPagamentoService.class, CaixaOperacionalService.class, ConfirmacaoPagamentoPixService.class,
        RecebivelService.class, LiquidacaoRecebivelService.class, CancelamentoVendaService.class,
        CreditoClienteService.class, DevolucaoVendaService.class})
@Transactional(propagation = Propagation.NOT_SUPPORTED)
class CreditoClientePdvTest {
    @Autowired VendaService vendas;
    @Autowired VendaRepository vendasRepo;
    @Autowired CancelamentoVendaService cancelamento;
    @Autowired DevolucaoVendaService devolucoes;
    @Autowired CreditoClienteService credito;
    @Autowired CaixaOperacionalService caixaOperacional;
    @MockitoBean ContaReceberService contasReceberService;
    @Autowired EmpresaRepository empresas;
    @Autowired UsuarioRepository usuarios;
    @Autowired CaixaRepository caixas;
    @Autowired SessaoCaixaRepository sessoes;
    @Autowired ProdutoRepository produtos;
    @Autowired ClienteRepository clientes;
    @Autowired FormaPagamentoRepository formas;
    @Autowired ConfiguracaoFormaPagamentoEmpresaRepository configuracoes;
    @Autowired ContaFinanceiraRepository contasFinanceiras;
    @Autowired ItemVendaRepository itens;
    @Autowired MovimentacaoCaixaRepository movimentosCaixa;
    @Autowired CreditoClienteEventoRepository creditoEventos;
    @Autowired PlatformTransactionManager transactions;
    @Autowired EntityManager em;

    @Test void creditoIntegralSemPagamentosReais() {
        var c = preparar("200.00");
        var resposta = faturar(c, "120.00", "120.00", List.of(), null);

        assertThat(resposta.status()).isEqualTo(StatusVenda.FATURADA);
        assertThat(resposta.total()).isEqualByComparingTo("120.00");
        assertThat(credito.saldoDisponivel(c.clienteId(), c.empresaId())).isEqualByComparingTo("80.00");
        assertThat(pagamentosDaVenda(c.vendaId())).isZero();
        assertThat(movimentosCaixa.findBySessaoIdAndEmpresaIdOrderByIdAsc(c.sessaoId(), c.empresaId())
                .stream().filter(m -> m.getTipo() == TipoMovimentacaoCaixa.VENDA)).isEmpty();
        assertThat(movimentosFinanceirosPorEmpresa(c.empresaId())).isZero();
        var venda = vendasEntity(c.vendaId());
        assertThat(venda.getValorPrazo()).isEqualByComparingTo("0.00");
        assertThat(venda.getValorRecebido()).isEqualByComparingTo("0.00");
        assertThat(eventosPorTipo(c.empresaId(), TipoEventoCreditoCliente.CONSUMO)).isEqualTo(1);
    }

    @Test void creditoParcialComPixPreservaComercialESemIngressoFicticio() {
        var c = preparar("80.00");
        var resposta = faturar(c, "120.00", "80.00",
                List.of(new PagamentoVendaRequestDTO(c.configPixId(), new BigDecimal("40.00"), new BigDecimal("40.00"))), null);

        assertThat(resposta.total()).isEqualByComparingTo("120.00");
        assertThat(credito.saldoDisponivel(c.clienteId(), c.empresaId())).isEqualByComparingTo("0.00");
        assertThat(pagamentosDaVenda(c.vendaId())).isEqualTo(1);
        assertThat(movimentosFinanceirosPorEmpresa(c.empresaId())).isZero();
        var venda = vendasEntity(c.vendaId());
        assertThat(venda.getValorRecebido()).isEqualByComparingTo("40.00");
        assertThat(venda.getValorPrazo()).isEqualByComparingTo("0.00");
    }

    @Test void creditoParcialComDinheiroMovimentaApenaOExcedenteEmCaixa() {
        var c = preparar("80.00");
        faturar(c, "120.00", "80.00",
                List.of(new PagamentoVendaRequestDTO(c.configDinheiroId(), new BigDecimal("40.00"), new BigDecimal("50.00"))), null);

        assertThat(credito.saldoDisponivel(c.clienteId(), c.empresaId())).isEqualByComparingTo("0.00");
        var venda = vendasEntity(c.vendaId());
        assertThat(venda.getValorRecebido()).isEqualByComparingTo("50.00");
        assertThat(venda.getTroco()).isEqualByComparingTo("10.00");
        assertThat(movimentosCaixa.findBySessaoIdAndEmpresaIdOrderByIdAsc(c.sessaoId(), c.empresaId())
                .stream().filter(m -> m.getTipo() == TipoMovimentacaoCaixa.VENDA))
                .singleElement().satisfies(m -> assertThat(m.getValor()).isEqualByComparingTo("40.00"));
        assertThat(caixaOperacional.resumo(c.sessaoId(), c.empresaId()).saldoEsperadoDinheiro())
                .isEqualByComparingTo("540.00");
    }

    @Test void creditoSemClienteIdentificadoEhRejeitado() {
        var c = preparar("200.00");
        var chave = UUID.randomUUID();
        var pedido = new VendaRequestDTO(chave,
                List.of(new VendaRequestDTO.Item(c.produtoId(), new BigDecimal("12"), new BigDecimal("10.00"))),
                null, BigDecimal.ZERO, new BigDecimal("120.00"),
                null, null, null, null, null, c.sessaoId(), null,
                List.of(), null, null, null, new BigDecimal("120.00"));

        assertThatThrownBy(() -> vendas.finalizar(pedido, c.autenticado()))
                .isInstanceOfSatisfying(ResponseStatusException.class,
                        e -> assertThat(e.getStatusCode()).isEqualTo(HttpStatus.CONFLICT));
        assertThat(vendasRepo.findByEmpresaIdAndUsuarioIdAndChaveRequisicao(
                c.empresaId(), c.usuarioId(), chave)).isEmpty();
        assertThat(credito.saldoDisponivel(c.clienteId(), c.empresaId())).isEqualByComparingTo("200.00");
        assertThat(eventosPorTipo(c.empresaId(), TipoEventoCreditoCliente.CONSUMO)).isZero();
    }

    @Test void creditoMaiorQueSaldoEhRejeitadoSemEfeitos() {
        var c = preparar("30.00");
        var chave = UUID.randomUUID();
        assertThatThrownBy(() -> faturar(c, "120.00", "50.00",
                List.of(new PagamentoVendaRequestDTO(c.configDinheiroId(), new BigDecimal("70.00"), new BigDecimal("70.00"))), chave))
                .isInstanceOfSatisfying(ResponseStatusException.class,
                        e -> assertThat(e.getStatusCode()).isEqualTo(HttpStatus.CONFLICT));
        assertThat(vendasRepo.findByEmpresaIdAndUsuarioIdAndChaveRequisicao(
                c.empresaId(), c.usuarioId(), chave)).isEmpty();
        assertThat(credito.saldoDisponivel(c.clienteId(), c.empresaId())).isEqualByComparingTo("30.00");
        assertThat(eventosPorTipo(c.empresaId(), TipoEventoCreditoCliente.CONSUMO)).isZero();
    }

    @Test void creditoMaiorQueTotalEhRejeitado() {
        var c = preparar("200.00");
        assertThatThrownBy(() -> faturar(c, "120.00", "130.00", List.of(), null))
                .isInstanceOfSatisfying(ResponseStatusException.class,
                        e -> assertThat(e.getStatusCode()).isEqualTo(HttpStatus.CONFLICT));
        assertThat(credito.saldoDisponivel(c.clienteId(), c.empresaId())).isEqualByComparingTo("200.00");
    }

    @Test void saldoFicaIsoladoPorEmpresa() {
        var c = preparar("200.00");
        var outra = novaEmpresaComOperador("99999999000199");
        assertThat(credito.saldoDisponivel(c.clienteId(), outra.empresaId())).isEqualByComparingTo("0.00");
        assertThat(credito.saldoDisponivel(c.clienteId(), c.empresaId())).isEqualByComparingTo("200.00");
    }

    @Test void duasVendasConcorrentesNaoConsomemOMesmoSaldo() throws Exception {
        var c = preparar("80.00");
        var chave1 = UUID.randomUUID();
        var chave2 = UUID.randomUUID();
        var pedido1 = pedido(c, chave1, "120.00", "60.00",
                List.of(new PagamentoVendaRequestDTO(c.configDinheiroId(), new BigDecimal("60.00"), new BigDecimal("60.00"))), null);
        var pedido2 = pedido(c, chave2, "120.00", "60.00",
                List.of(new PagamentoVendaRequestDTO(c.configDinheiroId(), new BigDecimal("60.00"), new BigDecimal("60.00"))), null);
        var primeiraDentroDaTransacao = new CountDownLatch(1);
        var liberarCommit = new CountDownLatch(1);
        try (var pool = Executors.newFixedThreadPool(2)) {
            var primeira = pool.submit(() -> new TransactionTemplate(transactions).execute(tx -> {
                var r = vendas.finalizar(pedido1, c.autenticado());
                primeiraDentroDaTransacao.countDown();
                try {
                    if (!liberarCommit.await(10, TimeUnit.SECONDS)) throw new IllegalStateException("timeout");
                } catch (InterruptedException e) {
                    Thread.currentThread().interrupt(); throw new IllegalStateException(e);
                }
                return r;
            }));
            assertThat(primeiraDentroDaTransacao.await(10, TimeUnit.SECONDS)).isTrue();
            var segunda = pool.submit(() -> vendas.finalizar(pedido2, c.autenticado()));
            try {
                assertThatThrownBy(() -> segunda.get(250, TimeUnit.MILLISECONDS)).isInstanceOf(TimeoutException.class);
            } finally { liberarCommit.countDown(); }
            primeira.get(10, TimeUnit.SECONDS);
            assertThatThrownBy(() -> segunda.get(10, TimeUnit.SECONDS))
                    .hasRootCauseInstanceOf(ResponseStatusException.class);
        }
        assertThat(credito.saldoDisponivel(c.clienteId(), c.empresaId())).isEqualByComparingTo("20.00");
        assertThat(eventosPorTipo(c.empresaId(), TipoEventoCreditoCliente.CONSUMO)).isEqualTo(1);
    }

    @Test void faturamentoComCreditoEhIdempotentePorChave() {
        var c = preparar("200.00");
        var chave = UUID.randomUUID();
        var primeira = faturar(c, "120.00", "120.00", List.of(), chave);
        var repetida = faturar(c, "120.00", "120.00", List.of(), chave);
        assertThat(repetida.id()).isEqualTo(primeira.id());
        assertThat(credito.saldoDisponivel(c.clienteId(), c.empresaId())).isEqualByComparingTo("80.00");
        assertThat(eventosPorTipo(c.empresaId(), TipoEventoCreditoCliente.CONSUMO)).isEqualTo(1);
    }

    @Test void cancelamentoRestauraCreditoConsumidoUmaUnicaVez() {
        var c = preparar("200.00");
        faturar(c, "120.00", "120.00", List.of(), null);
        assertThat(credito.saldoDisponivel(c.clienteId(), c.empresaId())).isEqualByComparingTo("80.00");

        cancelamento.cancelarVendaFaturada(c.vendaId(), c.autenticado());
        assertThat(vendasEntity(c.vendaId()).getStatus()).isEqualTo(StatusVenda.CANCELADA);
        assertThat(credito.saldoDisponivel(c.clienteId(), c.empresaId())).isEqualByComparingTo("200.00");
        assertThat(eventosPorTipo(c.empresaId(), TipoEventoCreditoCliente.RESTAURACAO)).isEqualTo(1);

        cancelamento.cancelarVendaFaturada(c.vendaId(), c.autenticado());
        assertThat(eventosPorTipo(c.empresaId(), TipoEventoCreditoCliente.RESTAURACAO)).isEqualTo(1);
        assertThat(credito.saldoDisponivel(c.clienteId(), c.empresaId())).isEqualByComparingTo("200.00");
    }

    @Test void devolucaoParcialRestauraCreditoConsumidoProporcionalmente() {
        var c = preparar("200.00");
        faturar(c, "120.00", "120.00", List.of(), null);
        var itemVenda = itens.findByVendaId(c.vendaId()).getFirst().getId();

        var primeira = devolucoes.confirmar(new DevolucaoVendaRequestDTO(c.vendaId(), UUID.randomUUID(),
                c.sessaoId(), "Devolução parcial", List.of(new DevolucaoVendaRequestDTO.Item(itemVenda,
                new BigDecimal("6"), CondicaoItemDevolucao.PROPRIO_PARA_REVENDA)),
                null, null, null), c.autenticado());

        assertThat(primeira.valorRestauracao()).isEqualByComparingTo("60.00");
        assertThat(primeira.valorReembolso()).isEqualByComparingTo("0.00");
        assertThat(credito.saldoDisponivel(c.clienteId(), c.empresaId())).isEqualByComparingTo("140.00");
        assertThat(eventosPorTipo(c.empresaId(), TipoEventoCreditoCliente.RESTAURACAO)).isEqualTo(1);
        assertThat(componentesRestauracao(primeira.id(), c.empresaId())).isEqualByComparingTo("60.00");
        assertThat(movimentosCaixa.findBySessaoIdAndEmpresaIdOrderByIdAsc(c.sessaoId(), c.empresaId())
                .stream().filter(m -> m.getTipo() == TipoMovimentacaoCaixa.REEMBOLSO_DEVOLUCAO)).isEmpty();

        var segunda = devolucoes.confirmar(new DevolucaoVendaRequestDTO(c.vendaId(), UUID.randomUUID(),
                c.sessaoId(), "Devolução restante", List.of(new DevolucaoVendaRequestDTO.Item(itemVenda,
                new BigDecimal("6"), CondicaoItemDevolucao.PROPRIO_PARA_REVENDA)),
                null, null, null), c.autenticado());
        assertThat(segunda.valorRestauracao()).isEqualByComparingTo("60.00");
        assertThat(credito.saldoDisponivel(c.clienteId(), c.empresaId())).isEqualByComparingTo("200.00");
        assertThat(eventosPorTipo(c.empresaId(), TipoEventoCreditoCliente.RESTAURACAO)).isEqualTo(2);

        assertThatThrownBy(() -> devolucoes.confirmar(new DevolucaoVendaRequestDTO(c.vendaId(), UUID.randomUUID(),
                c.sessaoId(), "Excesso", List.of(new DevolucaoVendaRequestDTO.Item(itemVenda,
                BigDecimal.ONE, CondicaoItemDevolucao.PROPRIO_PARA_REVENDA)), null, null, null), c.autenticado()))
                .isInstanceOf(ResponseStatusException.class)
                .satisfies(e -> assertThat(((ResponseStatusException) e).getStatusCode()).isEqualTo(HttpStatus.CONFLICT));
        assertThat(eventosPorTipo(c.empresaId(), TipoEventoCreditoCliente.RESTAURACAO)).isEqualTo(2);
    }

    @Test void devolucaoComRestauracaoEExcedenteEmCreditoNovo() {
        var c = preparar("200.00");
        faturar(c, "120.00", "80.00",
                List.of(new PagamentoVendaRequestDTO(c.configDinheiroId(), new BigDecimal("40.00"), new BigDecimal("40.00"))), null);
        var itemVenda = itens.findByVendaId(c.vendaId()).getFirst().getId();

        var resposta = devolucoes.confirmar(new DevolucaoVendaRequestDTO(c.vendaId(), UUID.randomUUID(),
                c.sessaoId(), "Devolução total", List.of(new DevolucaoVendaRequestDTO.Item(itemVenda,
                new BigDecimal("12"), CondicaoItemDevolucao.PROPRIO_PARA_REVENDA)),
                null, null, new BigDecimal("40.00")), c.autenticado());

        assertThat(resposta.valorRestauracao()).isEqualByComparingTo("80.00");
        assertThat(resposta.valorCredito()).isEqualByComparingTo("40.00");
        assertThat(credito.saldoDisponivel(c.clienteId(), c.empresaId()))
                .isEqualByComparingTo("240.00");
    }

    private VendaEntity vendasEntity(Long vendaId) {
        return vendasRepo.findByIdAndEmpresaId(vendaId, empresaIdDa(vendaId)).orElseThrow();
    }

    private Long empresaIdDa(Long vendaId) {
        return em.createQuery("select v.empresa.id from VendaEntity v where v.id = :id", Long.class)
                .setParameter("id", vendaId).getSingleResult();
    }

    private long pagamentosDaVenda(Long vendaId) {
        return em.createQuery("select count(p) from PagamentoEntity p where p.venda.id = :id", Long.class)
                .setParameter("id", vendaId).getSingleResult();
    }

    private long movimentosFinanceirosPorEmpresa(Long empresaId) {
        return em.createQuery("select count(m) from MovimentacaoFinanceiraEntity m where m.empresa.id = :empresaId", Long.class)
                .setParameter("empresaId", empresaId).getSingleResult();
    }

    private long eventosPorTipo(Long empresaId, TipoEventoCreditoCliente tipo) {
        return em.createQuery("select count(e) from CreditoClienteEventoEntity e "
                        + "where e.empresa.id = :empresaId and e.tipo = :tipo", Long.class)
                .setParameter("empresaId", empresaId).setParameter("tipo", tipo).getSingleResult();
    }

    private BigDecimal componentesRestauracao(Long devolucaoId, Long empresaId) {
        return em.createQuery("select coalesce(sum(c.valor), 0) from DevolucaoComponenteFinanceiroEntity c "
                        + "where c.devolucao.id = :devolucaoId and c.empresa.id = :empresaId and c.tipo = 'RESTAURACAO_CREDITO'", BigDecimal.class)
                .setParameter("devolucaoId", devolucaoId).setParameter("empresaId", empresaId).getSingleResult();
    }

    private br.com.novexa.erp.dto.VendaResponseDTO faturar(Contexto c, String total, String creditoCliente,
            List<PagamentoVendaRequestDTO> pagamentos, UUID chaveFixa) {
        var chave = chaveFixa == null ? UUID.randomUUID() : chaveFixa;
        var resposta = vendas.finalizar(pedido(c, chave, total, creditoCliente, pagamentos, null), c.autenticado());
        c.vendaId(resposta.id());
        return resposta;
    }

    private VendaRequestDTO pedido(Contexto c, UUID chave, String total, String creditoCliente,
            List<PagamentoVendaRequestDTO> pagamentos, BigDecimal desconto) {
        return new VendaRequestDTO(chave,
                List.of(new VendaRequestDTO.Item(c.produtoId(), new BigDecimal("12"), new BigDecimal("10.00"))),
                c.clienteId(), desconto == null ? BigDecimal.ZERO : desconto, new BigDecimal(total),
                null, null, null, null, null, c.sessaoId(), null,
                pagamentos, null, null, null,
                creditoCliente == null ? null : new BigDecimal(creditoCliente));
    }

    private Contexto preparar(String saldoCredito) {
        return new TransactionTemplate(transactions).execute(tx -> {
            var empresa = new EmpresaEntity(); empresa.setRazaoSocial("PDV Crédito"); empresa.setCnpj(UUID.randomUUID().toString());
            empresa.setAtivo(true); empresa = empresas.saveAndFlush(empresa);
            var usuario = new UsuarioEntity(); usuario.setEmpresa(empresa); usuario.setCpf(UUID.randomUUID().toString());
            usuario.setNomeUsuario("Gerente"); usuario.setSenha("hash"); usuario.setAtivo(true);
            usuario.setPerfil(PerfilUsuario.ADMIN); usuario = usuarios.saveAndFlush(usuario);
            var caixa = new CaixaEntity(); caixa.setEmpresa(empresa); caixa.setDescricao("Caixa teste");
            caixa = caixas.saveAndFlush(caixa);
            var sessao = sessoes.saveAndFlush(new SessaoCaixaEntity(caixa, usuario, new BigDecimal("500.00")));
            var produto = new ProdutoEntity(); produto.setEmpresa(empresa); produto.setNome("Produto");
            produto.setUnidadeMedida("UN"); produto.setPrecoCusto(new BigDecimal("5.00"));
            produto.setPrecoVenda(new BigDecimal("10.00")); produto.setEstoqueAtual(new BigDecimal("100.000"));
            produto.setControlaEstoque(true); produto.setAtivo(true); produto = produtos.saveAndFlush(produto);
            var cliente = new ClienteEntity(); cliente.setEmpresa(empresa); cliente.setNome("Cliente");
            cliente.setTipoPessoa(TipoPessoa.FISICA); cliente.setAtivo(true); cliente = clientes.saveAndFlush(cliente);
            var formaDinheiro = formas.saveAndFlush(new FormaPagamentoEntity("Dinheiro", TipoFormaPagamento.DINHEIRO, true));
            var configDinheiro = configuracoes.saveAndFlush(
                    new ConfiguracaoFormaPagamentoEmpresaEntity(empresa, formaDinheiro, "Dinheiro", true, null));
            var formaPix = formas.saveAndFlush(new FormaPagamentoEntity("PIX", TipoFormaPagamento.PIX, true));
            var destino = contasFinanceiras.saveAndFlush(new ContaFinanceiraEntity(empresa,
                    "Carteira PIX", TipoContaFinanceira.CARTEIRA_DIGITAL, BigDecimal.ZERO));
            var configPix = configuracoes.saveAndFlush(
                    new ConfiguracaoFormaPagamentoEmpresaEntity(empresa, formaPix, "PIX", true, destino));
            var c = new Contexto(empresa.getId(), usuario.getId(), usuario.getCpf(), produto.getId(),
                    cliente.getId(), sessao.getId(), configDinheiro.getId(), configPix.getId());
            if (saldoCredito != null) {
                credito.eventos().saveAndFlush(CreditoClienteEventoEntity.emissaoPorDevolucao(cliente, null, null,
                        new BigDecimal(saldoCredito), usuario, UUID.randomUUID(), "seed teste"));
            }
            return c;
        });
    }

    private OutroEmpresa novaEmpresaComOperador(String cnpj) {
        return new TransactionTemplate(transactions).execute(tx -> {
            var empresa = new EmpresaEntity(); empresa.setRazaoSocial("Outra empresa");
            empresa.setCnpj(cnpj); empresa.setAtivo(true); empresa = empresas.saveAndFlush(empresa);
            return new OutroEmpresa(empresa.getId());
        });
    }

    private record OutroEmpresa(Long empresaId) { }

    private static final class Contexto {
        private final Long empresaId; private final Long usuarioId; private final String cpf;
        private final Long produtoId; private final Long clienteId; private final Long sessaoId;
        private final Long configDinheiroId; private final Long configPixId;
        private Long vendaId;
        Contexto(Long empresaId, Long usuarioId, String cpf, Long produtoId, Long clienteId, Long sessaoId,
                Long configDinheiroId, Long configPixId) {
            this.empresaId = empresaId; this.usuarioId = usuarioId; this.cpf = cpf; this.produtoId = produtoId;
            this.clienteId = clienteId; this.sessaoId = sessaoId;
            this.configDinheiroId = configDinheiroId; this.configPixId = configPixId;
        }
        Long empresaId() { return empresaId; }
        Long usuarioId() { return usuarioId; }
        Long clienteId() { return clienteId; }
        Long sessaoId() { return sessaoId; }
        Long configDinheiroId() { return configDinheiroId; }
        Long configPixId() { return configPixId; }
        Long produtoId() { return produtoId; }
        Long vendaId() { return vendaId; }
        void vendaId(Long id) { vendaId = id; }
        UsuarioAutenticado autenticado() { return new UsuarioAutenticado(usuarioId, cpf, empresaId, PerfilUsuario.ADMIN); }
    }
}
