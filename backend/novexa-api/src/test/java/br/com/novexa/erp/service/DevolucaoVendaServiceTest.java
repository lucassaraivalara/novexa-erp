package br.com.novexa.erp.service;

import br.com.novexa.erp.dto.ConfirmarReembolsoExternoRequestDTO;
import br.com.novexa.erp.dto.DevolucaoVendaRequestDTO;
import br.com.novexa.erp.entity.*;
import br.com.novexa.erp.repository.*;
import br.com.novexa.erp.security.UsuarioAutenticado;
import jakarta.persistence.EntityManager;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.orm.jpa.DataJpaTest;
import org.springframework.data.domain.Pageable;
import org.springframework.context.annotation.Import;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.http.HttpStatus;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionTemplate;
import org.springframework.web.server.ResponseStatusException;

import java.math.BigDecimal;
import java.time.LocalDate;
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
@Import({DevolucaoVendaService.class, MovimentacaoEstoqueService.class, CaixaOperacionalService.class,
        CancelamentoVendaService.class, LiquidacaoRecebivelService.class, CreditoClienteService.class})
@Transactional(propagation = Propagation.NOT_SUPPORTED)
class DevolucaoVendaServiceTest {
    @Autowired DevolucaoVendaService service;
    @Autowired CancelamentoVendaService cancelamento;
    @Autowired CaixaOperacionalService caixaOperacional;
    @MockitoBean ContaReceberService contasReceberService;
    @MockitoBean PagamentoService pagamentosCancelar;
    @Autowired MovimentacaoEstoqueService estoque;
    @Autowired EmpresaRepository empresas;
    @Autowired UsuarioRepository usuarios;
    @Autowired CaixaRepository caixas;
    @Autowired SessaoCaixaRepository sessoes;
    @Autowired ProdutoRepository produtos;
    @Autowired VendaRepository vendas;
    @Autowired ItemVendaRepository itens;
    @Autowired FormaPagamentoRepository formas;
    @Autowired PagamentoRepository pagamentos;
    @Autowired MovimentacaoCaixaRepository movimentosCaixa;
    @Autowired MovimentacaoEstoqueRepository movimentosEstoque;
    @Autowired MovimentacaoFinanceiraRepository movimentosFinanceiros;
    @Autowired DevolucaoVendaRepository devolucoes;
    @Autowired ContaReceberRepository contasReceber;
    @Autowired ContaReceberCompensacaoRepository compensacoesDivida;
    @Autowired DevolucaoComponenteFinanceiroRepository componentesFinanceiros;
    @Autowired ReembolsoExternoDevolucaoRepository reembolsosExternos;
    @Autowired CreditoClienteEventoRepository creditoEventos;
    @Autowired PlatformTransactionManager transactions;
    @Autowired EntityManager em;

    @Test void confirmaComVendaOriginalFechadaERepeticaoIdempotente() {
        var c = prepararVenda(25, 30, true);
        var chave = UUID.randomUUID();
        var request = request(c, chave, 1);

        var primeira = service.confirmar(request, c.autenticado());
        var repetida = service.confirmar(request, c.autenticado());

        assertThat(repetida.id()).isEqualTo(primeira.id());
        assertThat(devolucoes.findByEmpresaIdAndChaveRequisicao(c.empresaId(), chave)).isPresent();
        assertThat(saldo(c.produto())).isEqualByComparingTo("9.000");
        assertThat(primeira.valorReembolso()).isEqualByComparingTo("10.00");
        assertThat(primeira.valorAbatimento()).isEqualByComparingTo("0.00");
        assertThatThrownBy(() -> service.confirmar(request(c, chave, 2), c.autenticado()))
                .isInstanceOf(ResponseStatusException.class)
                .satisfies(e -> assertThat(((ResponseStatusException) e).getStatusCode()).isEqualTo(HttpStatus.CONFLICT));
        assertThat(primeira.movimentacaoCaixaId()).isNotNull();
        var movimento = movimentosCaixa.findById(primeira.movimentacaoCaixaId()).orElseThrow();
        assertThat(movimento.getTipo()).isEqualTo(TipoMovimentacaoCaixa.REEMBOLSO_DEVOLUCAO);
        assertThat(movimento.getSessao().getId()).isEqualTo(c.sessaoAtualId());
        assertThat(caixaOperacional.resumo(c.sessaoAtualId(), c.empresaId()).saldoEsperadoDinheiro()).isEqualByComparingTo("20.00");
        var sessaoAtual = sessoes.findByIdAndEmpresaId(c.sessaoAtualId(), c.empresaId()).orElseThrow();
        sessaoAtual.fechar(usuarios.findByIdAndEmpresaId(c.usuarioId(), c.empresaId()).orElseThrow(), new BigDecimal("20.00"));
        sessoes.saveAndFlush(sessaoAtual);
        var fechamento = caixaOperacional.resumo(c.sessaoAtualId(), c.empresaId());
        assertThat(fechamento.status()).isEqualTo(StatusSessaoCaixa.FECHADO);
        assertThat(fechamento.saldoEsperadoDinheiro()).isEqualByComparingTo("20.00");
        assertThat(fechamento.saldoFinalInformado()).isEqualByComparingTo("20.00");
        assertThat(fechamento.diferenca()).isEqualByComparingTo("0.00");
    }

    @Test void produtoAvariadoNaoRetornaAoEstoqueDisponivel() {
        var c = prepararVenda(20, 30, true);
        var request = new DevolucaoVendaRequestDTO(c.vendaId(), UUID.randomUUID(), c.sessaoAtualId(),
                "Produto avariado",
                java.util.List.of(new DevolucaoVendaRequestDTO.Item(c.itemVendaId(), BigDecimal.ONE,
                        CondicaoItemDevolucao.AVARIADO)),
                new BigDecimal("10.00"), MeioReembolsoDevolucao.DINHEIRO, new BigDecimal("0.00"));
        var resposta = service.confirmar(request, c.autenticado());

        assertThat(resposta.itens().getFirst().movimentacaoEstoqueId()).isNull();
        assertThat(saldo(c.produto())).isEqualByComparingTo("8.000");
        assertThat(movimentosEstoque.findByEmpresaIdAndProdutoIdOrderByDataHoraDesc(c.empresaId(), c.produto().getId())
                .stream().filter(m -> m.getOrigem() == OrigemMovimentacaoEstoque.DEVOLUCAO)).isEmpty();
        assertThat(resposta.valorReembolso()).isEqualByComparingTo("10.00");
    }

    @Test void operadorSemPerfilGerencialNaoConfirma() {
        var c = prepararVenda(20, 30, true);
        new TransactionTemplate(transactions).executeWithoutResult(tx -> {
            var usuario = usuarios.findByIdAndEmpresaId(c.usuarioId(), c.empresaId()).orElseThrow();
            usuario.setPerfil(PerfilUsuario.OPERADOR);
        });

        assertThatThrownBy(() -> service.confirmar(request(c, UUID.randomUUID(), 1), c.autenticado()))
                .isInstanceOf(ResponseStatusException.class)
                .satisfies(e -> assertThat(((ResponseStatusException) e).getStatusCode()).isEqualTo(HttpStatus.FORBIDDEN));
        assertThat(saldo(c.produto())).isEqualByComparingTo("8.000");
    }

    @Test void produtoSemControleNaoCriaMovimentoFisico() {
        var c = prepararVenda(20, 30, true, false, false);
        var chave = UUID.randomUUID();
        var response = service.confirmar(request(c, chave, 1), c.autenticado());

        assertThat(response.itens().getFirst().movimentacaoEstoqueId()).isNull();
        assertThat(saldo(c.produto())).isEqualByComparingTo("10.000");
        assertThat(movimentosEstoque.findByEmpresaIdAndProdutoIdOrderByDataHoraDesc(c.empresaId(), c.produto().getId())
                .stream().filter(m -> m.getOrigem() == OrigemMovimentacaoEstoque.DEVOLUCAO)).isEmpty();
    }

    @Test void kitComboFicaBloqueadoAntesDeQualquerEfeito() {
        var c = prepararVenda(20, 30, true, false, true);
        var chave = UUID.randomUUID();
        assertThatThrownBy(() -> service.confirmar(request(c, chave, 1), c.autenticado()))
                .isInstanceOf(ResponseStatusException.class);
        assertThat(devolucoes.findByEmpresaIdAndChaveRequisicao(c.empresaId(), chave)).isEmpty();
        assertThat(movimentosCaixa.findBySessaoIdAndEmpresaIdOrderByIdAsc(c.sessaoAtualId(), c.empresaId())
                .stream().filter(m -> m.getTipo() == TipoMovimentacaoCaixa.REEMBOLSO_DEVOLUCAO)).isEmpty();
    }

    @Test void vendaComPagamentoMistoAceitaDevolucaoComReembolsoExternoPendente() {
        var c = prepararVenda(20, 30, true);
        new TransactionTemplate(transactions).executeWithoutResult(tx -> {
            var venda = vendas.findById(c.vendaId()).orElseThrow();
            var usuario = usuarios.findById(c.usuarioId()).orElseThrow();
            var formaPix = formas.saveAndFlush(new FormaPagamentoEntity("PIX teste", TipoFormaPagamento.PIX, true));
            pagamentos.saveAndFlush(new PagamentoEntity(venda, usuario, formaPix, null, 2, BigDecimal.ONE, null));
        });
        var resposta = service.confirmar(
                requestDestinos(c, UUID.randomUUID(), 1, new BigDecimal("10.00"), MeioReembolsoDevolucao.PIX, null),
                c.autenticado());

        assertThat(resposta.movimentacaoCaixaId()).isNull();
        assertThat(movimentosCaixa.findBySessaoIdAndEmpresaIdOrderByIdAsc(c.sessaoAtualId(), c.empresaId())
                .stream().filter(m -> m.getTipo() == TipoMovimentacaoCaixa.REEMBOLSO_DEVOLUCAO)).isEmpty();
        var componente = resposta.componentes().stream()
                .filter(comp -> comp.tipo() == TipoComponenteFinanceiroDevolucao.REEMBOLSO).findFirst().orElseThrow();
        assertThat(componente.meioReembolso()).isEqualTo(MeioReembolsoDevolucao.PIX);
        assertThat(componente.reembolsoExternoId()).isNotNull();
        assertThat(componente.statusReembolsoExterno()).isEqualTo(StatusReembolsoExterno.PENDENTE);
        assertThat(reembolsosExternos.findByIdAndEmpresaId(componente.reembolsoExternoId(), c.empresaId())).isPresent();
        assertThat(movimentosFinanceirosPorEmpresa(c.empresaId())).isZero();

        var confirmado = service.confirmarReembolsoExterno(componente.reembolsoExternoId(),
                new ConfirmarReembolsoExternoRequestDTO("Comprovante PIX end-to-end E123"), c.autenticado());
        var depois = confirmado.componentes().stream()
                .filter(comp -> comp.tipo() == TipoComponenteFinanceiroDevolucao.REEMBOLSO).findFirst().orElseThrow();
        assertThat(depois.statusReembolsoExterno()).isEqualTo(StatusReembolsoExterno.CONFIRMADO);
        // Repetição da confirmação não duplica efeitos.
        var repetido = service.confirmarReembolsoExterno(componente.reembolsoExternoId(),
                new ConfirmarReembolsoExternoRequestDTO("Comprovante PIX end-to-end E123"), c.autenticado());
        var componenteRepetido = repetido.componentes().stream()
                .filter(comp -> comp.tipo() == TipoComponenteFinanceiroDevolucao.REEMBOLSO).findFirst().orElseThrow();
        assertThat(componenteRepetido.statusReembolsoExterno()).isEqualTo(StatusReembolsoExterno.CONFIRMADO);
        assertThat(reembolsosExternos.findByIdAndEmpresaId(componente.reembolsoExternoId(), c.empresaId())).isPresent();
        assertThat(movimentosFinanceirosPorEmpresa(c.empresaId())).isZero();
    }

    @Test void confirmarReembolsoExternoSemEvidenciaMantemPendente() {
        var c = prepararVenda(20, 30, true);
        var resposta = service.confirmar(
                requestDestinos(c, UUID.randomUUID(), 1, new BigDecimal("10.00"), MeioReembolsoDevolucao.PIX, null),
                c.autenticado());
        var reembolsoId = resposta.componentes().stream()
                .filter(comp -> comp.tipo() == TipoComponenteFinanceiroDevolucao.REEMBOLSO).findFirst().orElseThrow()
                .reembolsoExternoId();

        assertThatThrownBy(() -> service.confirmarReembolsoExterno(reembolsoId,
                new ConfirmarReembolsoExternoRequestDTO(" "), c.autenticado()))
                .isInstanceOf(ResponseStatusException.class)
                .satisfies(e -> assertThat(((ResponseStatusException) e).getStatusCode()).isEqualTo(HttpStatus.CONFLICT));
        assertThat(reembolsosExternos.findByIdAndEmpresaId(reembolsoId, c.empresaId()).orElseThrow().getStatus())
                .isEqualTo(StatusReembolsoExterno.PENDENTE);
    }

    @Test void devolucaoAbateDividaDaPropriaVendaSemRegistrarRecebimento() {
        var c = prepararVenda(20, 30, true);
        vincularCliente(c);
        criarDivida(c, "20.00");
        var resposta = service.confirmar(requestDestinos(c, UUID.randomUUID(), 2, null, null, null), c.autenticado());

        assertThat(resposta.valorAbatimento()).isEqualByComparingTo("20.00");
        assertThat(resposta.valorReembolso()).isEqualByComparingTo("0.00");
        assertThat(resposta.valorCredito()).isEqualByComparingTo("0.00");
        var conta = contasReceber.findByIdAndEmpresaId(c.contaReceberId(), c.empresaId()).orElseThrow();
        assertThat(conta.getValorCompensado()).isEqualByComparingTo("20.00");
        assertThat(conta.getValorRecebido()).isEqualByComparingTo("0.00");
        assertThat(conta.getSaldo()).isEqualByComparingTo("0.00");
        assertThat(conta.getStatus()).isEqualTo(StatusContaReceber.COMPENSADA);
        assertThat(compensacoesDivida.somarCompensado(c.contaReceberId(), c.empresaId())).isEqualByComparingTo("20.00");
        assertThat(movimentosFinanceirosPorEmpresa(c.empresaId())).isZero();
        assertThat(movimentosCaixa.findBySessaoIdAndEmpresaIdOrderByIdAsc(c.sessaoAtualId(), c.empresaId())
                .stream().filter(m -> m.getTipo() == TipoMovimentacaoCaixa.REEMBOLSO_DEVOLUCAO)).isEmpty();
        assertThat(componentesFinanceiros.listarPorDevolucao(resposta.id(), c.empresaId())).hasSize(1);
    }

    @Test void devolucaoComDividaParcialAbatePrimeiroEExcedenteVaiAReembolso() {
        var c = prepararVenda(20, 30, true);
        vincularCliente(c);
        criarDivida(c, "5.00");
        var resposta = service.confirmar(
                requestDestinos(c, UUID.randomUUID(), 2, new BigDecimal("15.00"), MeioReembolsoDevolucao.DINHEIRO, null),
                c.autenticado());

        assertThat(resposta.valorAbatimento()).isEqualByComparingTo("5.00");
        assertThat(resposta.valorReembolso()).isEqualByComparingTo("15.00");
        var conta = contasReceber.findByIdAndEmpresaId(c.contaReceberId(), c.empresaId()).orElseThrow();
        assertThat(conta.getValorCompensado()).isEqualByComparingTo("5.00");
        assertThat(conta.getStatus()).isEqualTo(StatusContaReceber.COMPENSADA);
        assertThat(resposta.movimentacaoCaixaId()).isNotNull();
        assertThat(movimentosFinanceirosPorEmpresa(c.empresaId())).isZero();
    }

    @Test void falhaNoReembolsoDesfazAbatimentoEstoqueECaixa() {
        var c = prepararVenda(20, 0, true);
        vincularCliente(c);
        criarDivida(c, "5.00");
        var chave = UUID.randomUUID();
        assertThatThrownBy(() -> service.confirmar(
                requestDestinos(c, chave, 2, new BigDecimal("15.00"), MeioReembolsoDevolucao.DINHEIRO, null),
                c.autenticado()))
                .isInstanceOf(ResponseStatusException.class)
                .satisfies(e -> assertThat(((ResponseStatusException) e).getStatusCode()).isEqualTo(HttpStatus.CONFLICT));
        assertThat(devolucoes.findByEmpresaIdAndChaveRequisicao(c.empresaId(), chave)).isEmpty();
        var conta = contasReceber.findByIdAndEmpresaId(c.contaReceberId(), c.empresaId()).orElseThrow();
        assertThat(conta.getValorCompensado()).isEqualByComparingTo("0.00");
        assertThat(compensacoesDivida.somarCompensado(c.contaReceberId(), c.empresaId())).isEqualByComparingTo("0.00");
        assertThat(saldo(c.produto())).isEqualByComparingTo("8.000");
        assertThat(movimentosCaixa.findBySessaoIdAndEmpresaIdOrderByIdAsc(c.sessaoAtualId(), c.empresaId())
                .stream().filter(m -> m.getTipo() == TipoMovimentacaoCaixa.REEMBOLSO_DEVOLUCAO)).isEmpty();
    }

    @Test void destinosQueNaoFechamValorReconhecidoSaoRejeitados() {
        var c = prepararVenda(20, 30, true);
        var chave = UUID.randomUUID();
        assertThatThrownBy(() -> service.confirmar(
                requestDestinos(c, chave, 1, new BigDecimal("5.00"), MeioReembolsoDevolucao.DINHEIRO, null),
                c.autenticado()))
                .isInstanceOf(ResponseStatusException.class)
                .satisfies(e -> assertThat(((ResponseStatusException) e).getStatusCode()).isEqualTo(HttpStatus.CONFLICT));
        assertThat(devolucoes.findByEmpresaIdAndChaveRequisicao(c.empresaId(), chave)).isEmpty();
    }

    @Test void creditoExigeClienteIdentificadoNaVendaOriginal() {
        var c = prepararVenda(20, 30, true);
        var chave = UUID.randomUUID();
        assertThatThrownBy(() -> service.confirmar(
                requestDestinos(c, chave, 1, new BigDecimal("0.00"), null, new BigDecimal("10.00")),
                c.autenticado()))
                .isInstanceOf(ResponseStatusException.class)
                .satisfies(e -> assertThat(((ResponseStatusException) e).getStatusCode()).isEqualTo(HttpStatus.CONFLICT));
        assertThat(devolucoes.findByEmpresaIdAndChaveRequisicao(c.empresaId(), chave)).isEmpty();
        assertThat(eventosCreditoPorEmpresa(c.empresaId())).isZero();
    }

    @Test void creditoEmiteEventoRastreavelNoLedgerComSaldoDerivado() {
        var c = prepararVenda(20, 30, true);
        vincularCliente(c);
        var resposta = service.confirmar(
                requestDestinos(c, UUID.randomUUID(), 1, new BigDecimal("0.00"), null, new BigDecimal("10.00")),
                c.autenticado());

        assertThat(resposta.valorCredito()).isEqualByComparingTo("10.00");
        var componente = resposta.componentes().stream()
                .filter(comp -> comp.tipo() == TipoComponenteFinanceiroDevolucao.CREDITO).findFirst().orElseThrow();
        assertThat(componente.eventoCreditoId()).isNotNull();
        var evento = creditoEventos.findById(componente.eventoCreditoId()).orElseThrow();
        assertThat(evento.getTipo()).isEqualTo(TipoEventoCreditoCliente.EMISSAO);
        assertThat(evento.getDevolucao().getId()).isEqualTo(resposta.id());
        assertThat(evento.getVendaOrigem().getId()).isEqualTo(c.vendaId());
        assertThat(creditoEventos.saldoDisponivel(c.clienteId(), c.empresaId())).isEqualByComparingTo("10.00");
        assertThat(movimentosFinanceirosPorEmpresa(c.empresaId())).isZero();
        assertThat(movimentosCaixa.findBySessaoIdAndEmpresaIdOrderByIdAsc(c.sessaoAtualId(), c.empresaId())
                .stream().filter(m -> m.getTipo() == TipoMovimentacaoCaixa.REEMBOLSO_DEVOLUCAO)).isEmpty();
    }

    @Test void elegibilidadeAceitaQualquerVendaFaturadaEMostraDividaESituacao() {
        var c = prepararVenda(20, 30, true);
        vincularCliente(c);
        criarDivida(c, "20.00");
        var elegibilidade = service.elegibilidade(c.vendaId(), c.autenticado());

        assertThat(elegibilidade.elegivel()).isTrue();
        assertThat(elegibilidade.bloqueios()).isEmpty();
        assertThat(elegibilidade.valorDividaPendente()).isEqualByComparingTo("20.00");
        assertThat(elegibilidade.situacaoDevolucao()).isEqualTo(SituacaoDevolucao.NENHUMA);

        service.confirmar(requestDestinos(c, UUID.randomUUID(), 1, null, null, null), c.autenticado());
        var depois = service.elegibilidade(c.vendaId(), c.autenticado());
        assertThat(depois.situacaoDevolucao()).isEqualTo(SituacaoDevolucao.PARCIAL);
        assertThat(depois.valorDividaPendente()).isEqualByComparingTo("10.00");
    }

    @Test void vendaCanceladaNaoAceitaDevolucao() {
        var c = prepararVenda(20, 30, true);
        new TransactionTemplate(transactions).executeWithoutResult(tx -> {
            var venda = vendas.findById(c.vendaId()).orElseThrow();
            venda.setStatus(StatusVenda.CANCELADA);
        });
        var chave = UUID.randomUUID();
        assertThatThrownBy(() -> service.confirmar(request(c, chave, 1), c.autenticado()))
                .isInstanceOf(ResponseStatusException.class);
        assertThat(devolucoes.findByEmpresaIdAndChaveRequisicao(c.empresaId(), chave)).isEmpty();
        assertThat(saldo(c.produto())).isEqualByComparingTo("8.000");
    }

    @Test void historicoSemBaixaOriginalFicaBloqueado() {
        var c = prepararVenda(20, 30, true);
        new TransactionTemplate(transactions).executeWithoutResult(tx -> {
            em.createNativeQuery("update itens_venda set movimentacao_estoque_id = null where id = :id")
                    .setParameter("id", c.itemVendaId()).executeUpdate();
            em.clear();
        });
        var chave = UUID.randomUUID();
        assertThatThrownBy(() -> service.confirmar(request(c, chave, 1), c.autenticado()))
                .isInstanceOf(ResponseStatusException.class);
        assertThat(devolucoes.findByEmpresaIdAndChaveRequisicao(c.empresaId(), chave)).isEmpty();
        assertThat(saldo(c.produto())).isEqualByComparingTo("8.000");
    }

    @Test void outroTenantNaoLocalizaNemConfirmaVenda() {
        var c = prepararVenda(20, 30, true);
        var outro = new TransactionTemplate(transactions).execute(tx -> {
            var empresa = new EmpresaEntity(); empresa.setRazaoSocial("Outra empresa"); empresa.setAtivo(true);
            empresa = empresas.saveAndFlush(empresa);
            var usuario = new UsuarioEntity(); usuario.setEmpresa(empresa); usuario.setCpf(UUID.randomUUID().toString());
            usuario.setNomeUsuario("Admin externo"); usuario.setSenha("hash"); usuario.setAtivo(true); usuario.setPerfil(PerfilUsuario.ADMIN);
            usuario = usuarios.saveAndFlush(usuario);
            return new UsuarioAutenticado(usuario.getId(), usuario.getCpf(), empresa.getId(), PerfilUsuario.ADMIN);
        });
        assertThatThrownBy(() -> service.confirmar(request(c, UUID.randomUUID(), 1), outro))
                .isInstanceOf(ResponseStatusException.class)
                .satisfies(e -> assertThat(((ResponseStatusException) e).getStatusCode()).isEqualTo(HttpStatus.NOT_FOUND));
        assertThatThrownBy(() -> service.elegibilidade(c.vendaId(), outro))
                .isInstanceOf(ResponseStatusException.class)
                .satisfies(e -> assertThat(((ResponseStatusException) e).getStatusCode()).isEqualTo(HttpStatus.NOT_FOUND));
        assertThat(saldo(c.produto())).isEqualByComparingTo("8.000");
    }

    @Test void cancelamentoIntegralFicaBloqueadoDepoisDaDevolucao() {
        var c = prepararVenda(20, 30, true);
        service.confirmar(request(c, UUID.randomUUID(), 1), c.autenticado());

        assertThatThrownBy(() -> cancelamento.cancelarVendaFaturada(c.vendaId(), c.autenticado()))
                .isInstanceOf(ResponseStatusException.class)
                .satisfies(e -> assertThat(((ResponseStatusException) e).getStatusCode()).isEqualTo(HttpStatus.CONFLICT));
        assertThat(vendas.findByIdAndEmpresaId(c.vendaId(), c.empresaId()).orElseThrow().getStatus())
                .isEqualTo(StatusVenda.FATURADA);
        assertThat(saldo(c.produto())).isEqualByComparingTo("9.000");
    }

    @Test void saldoInsuficienteDesfazDevolucaoEstoqueECaixa() {
        var c = prepararVenda(20, 0, true);
        var chave = UUID.randomUUID();
        assertThatThrownBy(() -> service.confirmar(request(c, chave, 1), c.autenticado()))
                .isInstanceOf(ResponseStatusException.class)
                .satisfies(e -> assertThat(((ResponseStatusException) e).getStatusCode()).isEqualTo(HttpStatus.CONFLICT));
        assertThat(devolucoes.findByEmpresaIdAndChaveRequisicao(c.empresaId(), chave)).isEmpty();
        assertThat(movimentosEstoque.findByEmpresaIdAndProdutoIdOrderByDataHoraDesc(c.empresaId(), c.produto().getId())
                .stream().filter(m -> m.getOrigem() == OrigemMovimentacaoEstoque.DEVOLUCAO)).isEmpty();
        assertThat(movimentosCaixa.findBySessaoIdAndEmpresaIdOrderByIdAsc(c.sessaoAtualId(), c.empresaId())
                .stream().filter(m -> m.getTipo() == TipoMovimentacaoCaixa.REEMBOLSO_DEVOLUCAO)).isEmpty();
        assertThat(saldo(c.produto())).isEqualByComparingTo("8.000");
    }

    @Test void duasConfirmacoesConcorrentesNaoDevolvemQuantidadeDuasVezes() throws Exception {
        var c = prepararVenda(20, 30, true);
        var primeiraChave = UUID.randomUUID();
        var segundaChave = UUID.randomUUID();
        var concluiuDentroDaTransacao = new CountDownLatch(1);
        var liberarCommit = new CountDownLatch(1);
        try (var pool = Executors.newFixedThreadPool(2)) {
            var primeira = pool.submit(() -> new TransactionTemplate(transactions).execute(tx -> {
                var result = service.confirmar(request(c, primeiraChave, 2), c.autenticado());
                concluiuDentroDaTransacao.countDown();
                try {
                    if (!liberarCommit.await(10, TimeUnit.SECONDS)) throw new IllegalStateException("timeout");
                } catch (InterruptedException e) {
                    Thread.currentThread().interrupt(); throw new IllegalStateException(e);
                }
                return result;
            }));
            assertThat(concluiuDentroDaTransacao.await(10, TimeUnit.SECONDS)).isTrue();
            var segunda = pool.submit(() -> service.confirmar(request(c, segundaChave, 2), c.autenticado()));
            try {
                assertThatThrownBy(() -> segunda.get(250, TimeUnit.MILLISECONDS)).isInstanceOf(TimeoutException.class);
            } finally { liberarCommit.countDown(); }
            primeira.get(10, TimeUnit.SECONDS);
            assertThatThrownBy(() -> segunda.get(10, TimeUnit.SECONDS))
                    .isInstanceOf(java.util.concurrent.ExecutionException.class)
                    .hasRootCauseInstanceOf(ResponseStatusException.class);
        }
        assertThat(devolucoes.findByEmpresaIdAndChaveRequisicao(c.empresaId(), primeiraChave)).isPresent();
        assertThat(saldo(c.produto())).isEqualByComparingTo("10.000");
        assertThat(movimentosCaixa.findBySessaoIdAndEmpresaIdOrderByIdAsc(c.sessaoAtualId(), c.empresaId())
                .stream().filter(m -> m.getTipo() == TipoMovimentacaoCaixa.REEMBOLSO_DEVOLUCAO)).hasSize(1);
    }

    @Test void devolucoesParciaisSucessivasRespeitamLimiteAcumuladoDoItem() {
        var c = prepararVenda(20, 30, true);

        var primeira = service.confirmar(request(c, UUID.randomUUID(), 1), c.autenticado());
        var segunda = service.confirmar(request(c, UUID.randomUUID(), 1), c.autenticado());

        assertThat(primeira.valorReembolso()).isEqualByComparingTo("10.00");
        assertThat(segunda.valorReembolso()).isEqualByComparingTo("10.00");
        assertThat(devolucoes.listarPorEmpresa(c.empresaId(), c.vendaId(), null, null, Pageable.unpaged()).getTotalElements()).isEqualTo(2);
        assertThat(saldo(c.produto())).isEqualByComparingTo("10.000");
        assertThat(movimentosCaixa.findBySessaoIdAndEmpresaIdOrderByIdAsc(c.sessaoAtualId(), c.empresaId())
                .stream().filter(m -> m.getTipo() == TipoMovimentacaoCaixa.REEMBOLSO_DEVOLUCAO)).hasSize(2);

        assertThatThrownBy(() -> service.confirmar(request(c, UUID.randomUUID(), 1), c.autenticado()))
                .isInstanceOf(ResponseStatusException.class)
                .satisfies(e -> assertThat(((ResponseStatusException) e).getStatusCode()).isEqualTo(HttpStatus.CONFLICT));
        assertThat(devolucoes.listarPorEmpresa(c.empresaId(), c.vendaId(), null, null, Pageable.unpaged()).getTotalElements()).isEqualTo(2);
        assertThat(saldo(c.produto())).isEqualByComparingTo("10.000");
    }

    @Test void concorrenciaDevolucaoECancelamentoNaoReverteVendaDuasVezes() throws Exception {
        var c = prepararVenda(20, 0, false);
        var devolucaoDentroDaTransacao = new CountDownLatch(1);
        var liberarCommit = new CountDownLatch(1);
        try (var pool = Executors.newFixedThreadPool(2)) {
            var devolucao = pool.submit(() -> new TransactionTemplate(transactions).execute(tx -> {
                var resposta = service.confirmar(request(c, UUID.randomUUID(), 1), c.autenticado());
                devolucaoDentroDaTransacao.countDown();
                try {
                    if (!liberarCommit.await(10, TimeUnit.SECONDS)) throw new IllegalStateException("timeout");
                } catch (InterruptedException e) {
                    Thread.currentThread().interrupt(); throw new IllegalStateException(e);
                }
                return resposta;
            }));
            assertThat(devolucaoDentroDaTransacao.await(10, TimeUnit.SECONDS)).isTrue();
            var cancelamentoConcorrente = pool.submit(() -> cancelamento.cancelarVendaFaturada(c.vendaId(), c.autenticado()));
            try {
                assertThatThrownBy(() -> cancelamentoConcorrente.get(250, TimeUnit.MILLISECONDS))
                        .isInstanceOf(TimeoutException.class);
            } finally { liberarCommit.countDown(); }
            devolucao.get(10, TimeUnit.SECONDS);
            assertThatThrownBy(() -> cancelamentoConcorrente.get(10, TimeUnit.SECONDS))
                    .isInstanceOf(java.util.concurrent.ExecutionException.class)
                    .hasRootCauseInstanceOf(ResponseStatusException.class);
        }
        assertThat(devolucoes.listarPorEmpresa(c.empresaId(), c.vendaId(), null, null, Pageable.unpaged()).getTotalElements()).isEqualTo(1);
        assertThat(vendas.findByIdAndEmpresaId(c.vendaId(), c.empresaId()).orElseThrow().getStatus())
                .isEqualTo(StatusVenda.FATURADA);
        assertThat(saldo(c.produto())).isEqualByComparingTo("9.000");
        assertThat(movimentosCaixa.findBySessaoIdAndEmpresaIdOrderByIdAsc(c.sessaoAtualId(), c.empresaId())
                .stream().filter(m -> m.getTipo() == TipoMovimentacaoCaixa.REEMBOLSO_DEVOLUCAO)).hasSize(1);
    }

    @Test void permiteDevolucaoDeVendaSimplesMesmoAposProdutoSerConvertidoEmKit() {
        var c = prepararVenda(25, 30, true, true, false);
        new TransactionTemplate(transactions).executeWithoutResult(tx -> {
            var p = produtos.findById(c.produto().getId()).orElseThrow();
            p.setComposto(true);
            p.setComposicaoVersao(1);
            produtos.saveAndFlush(p);
        });

        var resposta = service.confirmar(request(c, UUID.randomUUID(), 1), c.autenticado());
        assertThat(resposta.valorReembolso()).isEqualByComparingTo("10.00");
        assertThat(saldo(c.produto())).isEqualByComparingTo("9.000");
    }

    @Test void continuaBloqueandoDevolucaoDeVendaFaturadaJaComoKit() {
        var c = prepararVenda(25, 30, true, true, true);
        assertThatThrownBy(() -> service.confirmar(request(c, UUID.randomUUID(), 1), c.autenticado()))
                .isInstanceOf(ResponseStatusException.class)
                .hasMessageContaining("Kit/Combo não pode ser devolvido");
    }

    private long movimentosFinanceirosPorEmpresa(Long empresaId) {
        return em.createQuery("select count(m) from MovimentacaoFinanceiraEntity m where m.empresa.id = :empresaId", Long.class)
                .setParameter("empresaId", empresaId).getSingleResult();
    }

    private long eventosCreditoPorEmpresa(Long empresaId) {
        return em.createQuery("select count(e) from CreditoClienteEventoEntity e where e.empresa.id = :empresaId", Long.class)
                .setParameter("empresaId", empresaId).getSingleResult();
    }

    private DevolucaoVendaRequestDTO request(Contexto c, UUID chave, int unidades) {
        return requestDestinos(c, chave, unidades, new BigDecimal(unidades * 10), MeioReembolsoDevolucao.DINHEIRO, null);
    }

    private DevolucaoVendaRequestDTO requestDestinos(Contexto c, UUID chave, int unidades,
            BigDecimal valorReembolso, MeioReembolsoDevolucao meio, BigDecimal valorCredito) {
        return new DevolucaoVendaRequestDTO(c.vendaId(), chave, c.sessaoAtualId(), "Produto devolvido",
                java.util.List.of(new DevolucaoVendaRequestDTO.Item(c.itemVendaId(),
                        new BigDecimal(unidades), CondicaoItemDevolucao.PROPRIO_PARA_REVENDA)),
                valorReembolso, meio, valorCredito);
    }

    private void vincularCliente(Contexto c) {
        new TransactionTemplate(transactions).executeWithoutResult(tx -> {
            var empresa = empresas.findById(c.empresaId()).orElseThrow();
            var cliente = new ClienteEntity();
            cliente.setEmpresa(empresa); cliente.setNome("Cliente teste"); cliente.setTipoPessoa(TipoPessoa.FISICA);
            cliente = em.merge(cliente);
            var venda = vendas.findById(c.vendaId()).orElseThrow();
            venda.setCliente(cliente);
            c.clienteId(cliente.getId());
            c.contaReceberId(null);
        });
    }

    private void criarDivida(Contexto c, String valor) {
        new TransactionTemplate(transactions).executeWithoutResult(tx -> {
            var venda = vendas.findById(c.vendaId()).orElseThrow();
            var conta = ContaReceberEntity.daVenda(venda, new BigDecimal(valor),
                    LocalDate.now().plusDays(7), 1, 1);
            conta = contasReceber.saveAndFlush(conta);
            c.contaReceberId(conta.getId());
        });
    }

    private BigDecimal saldo(ProdutoEntity produto) {
        return produtos.findById(produto.getId()).orElseThrow().getEstoqueAtual();
    }

    private Contexto prepararVenda(int recebido, int saldoAtual, boolean fecharOriginal) {
        return prepararVenda(recebido, saldoAtual, fecharOriginal, true, false);
    }

    private Contexto prepararVenda(int recebido, int saldoAtual, boolean fecharOriginal, boolean controla, boolean kit) {
        return new TransactionTemplate(transactions).execute(tx -> {
            var empresa = new EmpresaEntity(); empresa.setRazaoSocial("Teste Devolução"); empresa.setAtivo(true);
            empresa = empresas.saveAndFlush(empresa);
            var usuario = new UsuarioEntity(); usuario.setEmpresa(empresa); usuario.setCpf(UUID.randomUUID().toString());
            usuario.setNomeUsuario("Gerente"); usuario.setSenha("hash"); usuario.setAtivo(true); usuario.setPerfil(PerfilUsuario.ADMIN);
            usuario = usuarios.saveAndFlush(usuario);
            var caixa = new CaixaEntity(); caixa.setEmpresa(empresa); caixa.setDescricao("Caixa teste"); caixa = caixas.saveAndFlush(caixa);
            var sessaoOriginal = sessoes.saveAndFlush(new SessaoCaixaEntity(caixa, usuario, BigDecimal.ZERO));
            var sessaoAtual = sessaoOriginal;
            var produto = new ProdutoEntity(); produto.setEmpresa(empresa); produto.setNome("Produto teste");
            produto.setUnidadeMedida("UN"); produto.setPrecoVenda(BigDecimal.TEN); produto.setPrecoCusto(BigDecimal.ONE);
            produto.setEstoqueAtual(new BigDecimal("10")); produto.setControlaEstoque(controla && !kit); produto.setAtivo(true);
            if (kit) { produto.setComposto(true); produto.setComposicaoVersao(1); }
            produto = produtos.saveAndFlush(produto);
            var venda = new VendaEntity(usuario, null); vendas.saveAndFlush(venda); venda.vincularSessaoCaixa(sessaoOriginal);
            var saida = controla && !kit ? estoque.movimentar(empresa.getId(), produto.getId(), usuario.getId(), TipoMovimentacaoEstoque.SAIDA,
                    OrigemMovimentacaoEstoque.VENDA, new BigDecimal("2"), "Venda teste") : null;
            var item = itens.saveAndFlush(new ItemVendaEntity(venda, produto, new BigDecimal("2"), BigDecimal.TEN,
                    new BigDecimal("20"), saida == null ? null : saida.getId(), 0));
            item.registrarControleEstoque(controla && !kit);
            itens.saveAndFlush(item);
            venda.setSubtotal(new BigDecimal("20")); venda.setDesconto(BigDecimal.ZERO); venda.setTotal(new BigDecimal("20"));
            BigDecimal valorRecebido = new BigDecimal(recebido);
            BigDecimal troco = valorRecebido.subtract(new BigDecimal("20"));
            venda.registrarFaturamento(UUID.randomUUID(), "venda teste", FormaPagamento.DINHEIRO,
                    valorRecebido, troco, BigDecimal.ZERO);
            vendas.saveAndFlush(venda);
            var forma = formas.saveAndFlush(new FormaPagamentoEntity("Dinheiro teste", TipoFormaPagamento.DINHEIRO, true));
            var pagamento = pagamentos.saveAndFlush(new PagamentoEntity(venda, usuario, forma,
                    null, 1, new BigDecimal("20"), valorRecebido));
            movimentosCaixa.saveAndFlush(new MovimentacaoCaixaEntity(sessaoOriginal, usuario, pagamento,
                    UUID.randomUUID(), TipoMovimentacaoCaixa.VENDA, new BigDecimal("20"), null));
            if (fecharOriginal) {
                sessaoOriginal.fechar(usuario, BigDecimal.ZERO); sessoes.saveAndFlush(sessaoOriginal);
                var saldo = new BigDecimal(saldoAtual);
                sessaoAtual = sessoes.saveAndFlush(new SessaoCaixaEntity(caixa, usuario, saldo));
            }
            return new Contexto(empresa.getId(), usuario.getId(), usuario.getCpf(), venda.getId(), item.getId(),
                    produto, sessaoAtual.getId());
        });
    }

    private static final class Contexto {
        private final Long empresaId; private final Long usuarioId; private final String cpf;
        private final Long vendaId; private final Long itemVendaId;
        private final ProdutoEntity produto; private final Long sessaoAtualId;
        private Long clienteId; private Long contaReceberId;
        Contexto(Long empresaId, Long usuarioId, String cpf, Long vendaId, Long itemVendaId,
                 ProdutoEntity produto, Long sessaoAtualId) {
            this.empresaId = empresaId; this.usuarioId = usuarioId; this.cpf = cpf; this.vendaId = vendaId;
            this.itemVendaId = itemVendaId; this.produto = produto; this.sessaoAtualId = sessaoAtualId;
        }
        Long empresaId() { return empresaId; }
        Long usuarioId() { return usuarioId; }
        String cpf() { return cpf; }
        Long vendaId() { return vendaId; }
        Long itemVendaId() { return itemVendaId; }
        ProdutoEntity produto() { return produto; }
        Long sessaoAtualId() { return sessaoAtualId; }
        UsuarioAutenticado autenticado() { return new UsuarioAutenticado(usuarioId, cpf, empresaId, PerfilUsuario.ADMIN); }
        Long clienteId() { return clienteId; }
        void clienteId(Long id) { clienteId = id; }
        Long contaReceberId() { return contaReceberId; }
        void contaReceberId(Long id) { contaReceberId = id; }
    }
}
