package br.com.novexa.erp.service;

import br.com.novexa.erp.dto.ConfirmarReembolsoExternoRequestDTO;
import br.com.novexa.erp.dto.DevolucaoVendaRequestDTO;
import br.com.novexa.erp.dto.DevolucaoVendaResponseDTO;
import br.com.novexa.erp.dto.DevolucaoVendaResumoDTO;
import br.com.novexa.erp.dto.DevolucaoVendaElegibilidadeDTO;
import br.com.novexa.erp.dto.PaginaResponseDTO;
import br.com.novexa.erp.entity.*;
import br.com.novexa.erp.repository.*;
import br.com.novexa.erp.security.UsuarioAutenticado;
import jakarta.persistence.EntityManager;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.*;
import java.util.HexFormat;

/** Confirmação interna; permanece sem endpoint comercial até a conclusão das integrações e ativação. */
@Service
public class DevolucaoVendaService {
    private final VendaRepository vendas;
    private final DevolucaoVendaRepository devolucoes;
    private final ItemDevolucaoVendaRepository itensDevolucao;
    private final MovimentacaoEstoqueRepository movimentosEstoque;
    private final ContaReceberRepository contasReceber;
    private final ContaReceberCompensacaoRepository compensacoesDivida;
    private final DevolucaoComponenteFinanceiroRepository componentesFinanceiros;
    private final ReembolsoExternoDevolucaoRepository reembolsosExternos;
    private final CreditoClienteService creditoCliente;
    private final MovimentacaoEstoqueService estoque;
    private final CaixaOperacionalService caixa;
    private final EntityManager em;

    public DevolucaoVendaService(VendaRepository vendas, DevolucaoVendaRepository devolucoes,
            ItemDevolucaoVendaRepository itensDevolucao,
            MovimentacaoEstoqueRepository movimentosEstoque,
            ContaReceberRepository contasReceber, ContaReceberCompensacaoRepository compensacoesDivida,
            DevolucaoComponenteFinanceiroRepository componentesFinanceiros,
            ReembolsoExternoDevolucaoRepository reembolsosExternos, CreditoClienteService creditoCliente,
            MovimentacaoEstoqueService estoque, CaixaOperacionalService caixa, EntityManager em) {
        this.vendas = vendas; this.devolucoes = devolucoes; this.itensDevolucao = itensDevolucao;
        this.movimentosEstoque = movimentosEstoque; this.contasReceber = contasReceber;
        this.compensacoesDivida = compensacoesDivida; this.componentesFinanceiros = componentesFinanceiros;
        this.reembolsosExternos = reembolsosExternos; this.creditoCliente = creditoCliente;
        this.estoque = estoque; this.caixa = caixa; this.em = em;
    }

    @Transactional(readOnly = true)
    public PaginaResponseDTO<DevolucaoVendaResumoDTO> listar(Long empresaId, Long vendaId,
            java.time.LocalDate dataInicial, java.time.LocalDate dataFinal, int page, int size, String sort) {
        if (dataInicial != null && dataFinal != null && dataFinal.isBefore(dataInicial))
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Data final deve ser igual ou posterior à inicial.");
        var pageable = br.com.novexa.erp.util.Paginacao.criar(page, size, sort,
                Set.of("id", "dataHora", "valorReembolso"), org.springframework.data.domain.Sort.Direction.DESC);
        var inicio = dataInicial == null ? null : dataInicial.atStartOfDay();
        var fim = dataFinal == null ? null : dataFinal.plusDays(1).atStartOfDay();
        return PaginaResponseDTO.de(devolucoes.listarPorEmpresa(empresaId, vendaId, inicio, fim, pageable),
                DevolucaoVendaResumoDTO::de);
    }

    @Transactional(readOnly = true)
    public DevolucaoVendaResponseDTO consultar(Long id, Long empresaId) {
        var devolucao = devolucoes.buscarDetalhePorIdAndEmpresaId(id, empresaId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Devolução não encontrada."));
        return DevolucaoVendaResponseDTO.de(devolucao);
    }

    @Transactional(readOnly = true)
    public DevolucaoVendaElegibilidadeDTO elegibilidade(Long vendaId, UsuarioAutenticado autenticado) {
        var venda = vendas.findByIdAndEmpresaId(vendaId, autenticado.empresaId())
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Venda não encontrada."));
        var bloqueios = new ArrayList<String>();
        if (venda.getStatus() != StatusVenda.FATURADA) bloqueios.add("Somente venda FATURADA pode receber devolução.");
        Map<Long, BigDecimal> valores = Map.of();
        try {
            if (venda.getSubtotal() == null || venda.getDesconto() == null || venda.getTotal() == null
                    || venda.getItens().stream().map(ItemVendaEntity::getSubtotal).reduce(BigDecimal.ZERO, BigDecimal::add).compareTo(venda.getSubtotal()) != 0
                    || venda.getSubtotal().subtract(venda.getDesconto()).compareTo(venda.getTotal()) != 0)
                throw conflito("Totais históricos da venda inconsistentes.");
            valores = CalculoDevolucao.ratear(venda.getItens().stream()
                    .map(i -> new CalculoDevolucao.Item(i.getId(), i.getOrdem(), i.getSubtotal())).toList(), venda.getDesconto());
        } catch (RuntimeException e) { bloqueios.add(motivo(e, "Totais históricos inconsistentes.")); }
        var itens = new ArrayList<DevolucaoVendaElegibilidadeDTO.Item>();
        for (var item : venda.getItens()) {
            BigDecimal original = valores.getOrDefault(item.getId(), BigDecimal.ZERO.setScale(2));
            BigDecimal quantidadeDevolvida = itensDevolucao.somarQuantidadeDevolvida(autenticado.empresaId(), item.getId());
            BigDecimal valorDevolvido = itensDevolucao.somarValorDevolvido(autenticado.empresaId(), item.getId());
            if (quantidadeDevolvida.compareTo(item.getQuantidade()) > 0 || valorDevolvido.compareTo(original) > 0)
                bloqueios.add("Histórico acumulado inconsistente no item " + item.getId() + ".");
            try { validarNaoKit(item); validarHistoricoEstoque(item, autenticado.empresaId()); }
            catch (RuntimeException e) { bloqueios.add("Item " + item.getId() + ": " + motivo(e, "histórico não elegível.")); }
            itens.add(new DevolucaoVendaElegibilidadeDTO.Item(item.getId(), item.getNomeProduto(), item.getQuantidade(),
                    quantidadeDevolvida, item.getQuantidade().subtract(quantidadeDevolvida), original, valorDevolvido,
                    original.subtract(valorDevolvido).max(BigDecimal.ZERO)));
        }
        var situacao = itens.stream().allMatch(i -> i.quantidadeDevolvida().signum() > 0
                        && i.quantidadeRestante().signum() == 0)
                ? SituacaoDevolucao.TOTAL
                : itens.stream().anyMatch(i -> i.quantidadeDevolvida().signum() > 0)
                ? SituacaoDevolucao.PARCIAL : SituacaoDevolucao.NENHUMA;
        var divida = contasReceber.dividaDaVenda(venda.getId(), autenticado.empresaId()).stream()
                .map(ContaReceberEntity::getSaldo).reduce(BigDecimal.ZERO, BigDecimal::add);
        var creditoConsumido = creditoCliente.consumidoPendenteDaVenda(venda);
        return new DevolucaoVendaElegibilidadeDTO(venda.getId(), bloqueios.isEmpty(), List.copyOf(bloqueios),
                situacao, divida, creditoConsumido,
                venda.getCliente() == null ? null : venda.getCliente().getId(), List.copyOf(itens));
    }

    private String motivo(RuntimeException e, String fallback) {
        if (e instanceof ResponseStatusException r && r.getReason() != null) return r.getReason();
        if (e instanceof IllegalArgumentException && e.getMessage() != null) return e.getMessage();
        return fallback;
    }

    @Transactional
    public DevolucaoVendaResponseDTO confirmar(DevolucaoVendaRequestDTO pedido, UsuarioAutenticado autenticado) {
        validarPedido(pedido, autenticado);
        var operador = vendas.bloquearOperador(autenticado.usuarioId(), autenticado.empresaId())
                .filter(u -> Boolean.TRUE.equals(u.getAtivo()) && Boolean.TRUE.equals(u.getEmpresa().getAtivo()))
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.FORBIDDEN, "Operador indisponível."));
        if (operador.getPerfil() != PerfilUsuario.ADMIN && operador.getPerfil() != PerfilUsuario.GERENTE)
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Somente ADMIN ou GERENTE pode confirmar devoluções.");

        var venda = vendas.findByIdAndEmpresaIdWithLock(pedido.vendaId(), autenticado.empresaId())
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Venda não encontrada."));
        em.refresh(venda);
        String resumo = resumo(pedido);
        var repetida = devolucoes.findByEmpresaIdAndChaveRequisicao(autenticado.empresaId(), pedido.chaveRequisicao());
        if (repetida.isPresent()) {
            if (!repetida.get().getResumoRequisicao().equals(resumo))
                throw conflito("Chave de requisição já utilizada com outros dados.");
            return DevolucaoVendaResponseDTO.de(repetida.get());
        }
        if (venda.getStatus() != StatusVenda.FATURADA)
            throw conflito(venda.getStatus() == StatusVenda.CANCELADA
                    ? "Venda cancelada não aceita devolução." : "Somente venda FATURADA pode receber devolução.");
        if (!Objects.equals(venda.getEmpresa().getId(), autenticado.empresaId()))
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Venda não encontrada.");

        Map<Long, BigDecimal> liquidosElegiveis;
        try {
            var subtotalItens = venda.getItens().stream().map(ItemVendaEntity::getSubtotal)
                    .reduce(BigDecimal.ZERO, BigDecimal::add);
            if (venda.getSubtotal() == null || venda.getDesconto() == null || venda.getTotal() == null
                    || subtotalItens.compareTo(venda.getSubtotal()) != 0
                    || venda.getSubtotal().subtract(venda.getDesconto()).compareTo(venda.getTotal()) != 0)
                throw new IllegalArgumentException("Totais históricos da venda inconsistentes.");
            liquidosElegiveis = CalculoDevolucao.ratear(venda.getItens().stream()
                    .map(i -> new CalculoDevolucao.Item(i.getId(), i.getOrdem(), i.getSubtotal())).toList(), venda.getDesconto());
        } catch (IllegalArgumentException e) {
            throw conflito(e.getMessage());
        }
        var itensVenda = venda.getItens().stream().collect(java.util.stream.Collectors.toMap(ItemVendaEntity::getId, i -> i));
        var linhas = new ArrayList<CalculoDevolucao.LinhaSolicitada>();
        var saidasOriginais = new HashMap<Long, MovimentacaoEstoqueEntity>();
        var produtosParaBloquear = new TreeSet<Long>();

        for (var solicitada : pedido.itens()) {
            ItemVendaEntity item = itensVenda.get(solicitada.itemVendaId());
            if (item == null) throw conflito("Item não pertence à venda original.");
            validarNaoKit(item);
            var saida = validarHistoricoEstoque(item, autenticado.empresaId());
            produtosParaBloquear.add(item.getProduto().getId());
            if (saida != null) {
                saidasOriginais.put(item.getId(), saida);
            }
            BigDecimal quantidadeAnterior = itensDevolucao.somarQuantidadeDevolvida(autenticado.empresaId(), item.getId());
            BigDecimal valorAnterior = itensDevolucao.somarValorDevolvido(autenticado.empresaId(), item.getId());
            if (quantidadeAnterior.signum() < 0 || quantidadeAnterior.compareTo(item.getQuantidade()) > 0)
                throw conflito("Quantidade já devolvida excede o histórico original do item.");
            BigDecimal liquidoItem = liquidosElegiveis.get(item.getId());
            BigDecimal valorAnteriorEsperado = quantidadeAnterior.signum() == 0 ? BigDecimal.ZERO.setScale(2)
                    : CalculoDevolucao.valorParcial(liquidoItem, item.getQuantidade(), BigDecimal.ZERO, quantidadeAnterior);
            if (valorAnterior.compareTo(valorAnteriorEsperado) != 0)
                throw conflito("Histórico de devoluções do item inconsistente; operação bloqueada.");
            linhas.add(new CalculoDevolucao.LinhaSolicitada(item, solicitada.quantidade(), quantidadeAnterior,
                    solicitada.condicao()));
        }

        if (!produtosParaBloquear.isEmpty()) {
            var produtos = vendas.bloquearProdutos(autenticado.empresaId(), List.copyOf(produtosParaBloquear));
            if (produtos.size() != produtosParaBloquear.size()) throw conflito("Produto indisponível para esta empresa.");
            produtos.forEach(em::refresh);
            for (var solicitada : pedido.itens()) {
                var item = itensVenda.get(solicitada.itemVendaId());
                if (item.getProduto().isComposto())
                    throw conflito("Kit/Combo não pode ser devolvido nesta fase.");
            }
        }

        // Dívida da própria venda bloqueada antes dos efeitos, em ordem determinística por id.
        var dividas = contasReceber.bloquearDividaDaVenda(venda.getId(), autenticado.empresaId());
        dividas.forEach(em::refresh);
        BigDecimal reconhecido;
        try {
            reconhecido = CalculoDevolucao.valorReconhecido(venda, linhas);
        } catch (IllegalArgumentException e) {
            throw conflito(e.getMessage());
        }
        var divida = dividas.stream().map(ContaReceberEntity::getSaldo)
                .reduce(BigDecimal.ZERO, BigDecimal::add);
        var abatimento = reconhecido.min(divida);
        // Crédito consumido pela venda é restaurado antes de qualquer reembolso ou crédito novo.
        var consumidoPendente = creditoCliente.consumidoPendenteDaVenda(venda);
        var restauracao = reconhecido.subtract(abatimento).min(consumidoPendente);
        var excedente = reconhecido.subtract(abatimento).subtract(restauracao);
        var valorReembolso = pedido.valorReembolso() == null ? BigDecimal.ZERO.setScale(2) : pedido.valorReembolso();
        var valorCredito = pedido.valorCredito() == null ? BigDecimal.ZERO.setScale(2) : pedido.valorCredito();
        var destinos = new CalculoDevolucao.Destinos(abatimento, valorReembolso, pedido.meioReembolso(),
                valorCredito, restauracao);
        try {
            CalculoDevolucao.validarDestinos(venda, destinos, reconhecido);
        } catch (IllegalArgumentException e) {
            throw conflito(e.getMessage());
        }

        var sessao = caixa.resolverSessao(pedido.sessaoCaixaId(), autenticado.empresaId(), operador.getId());
        DevolucaoVendaEntity devolucao;
        try {
            devolucao = CalculoDevolucao.preparar(venda.getEmpresa(), venda, operador, sessao,
                    pedido.chaveRequisicao(), resumo, pedido.motivo().strip(), linhas, destinos);
        } catch (IllegalArgumentException e) {
            throw conflito(e.getMessage());
        }
        devolucoes.saveAndFlush(devolucao); // Unicidade/idempotência antes de qualquer efeito físico ou financeiro.

        for (var linha : devolucao.getItens()) {
            var original = saidasOriginais.get(linha.getItemVenda().getId());
            if (original == null || linha.getCondicao() != CondicaoItemDevolucao.PROPRIO_PARA_REVENDA) continue;
            var retorno = estoque.registrarDevolucao(original, operador.getId(), linha.getQuantidade(),
                    motivoMovimento(venda.getId(), linha.getItemVenda().getId(), pedido.motivo()));
            linha.vincularMovimentacaoEstoque(retorno.getId());
        }

        aplicarAbatimentoDivida(devolucao, dividas, abatimento, operador, resumo);
        aplicarRestauracao(devolucao, restauracao, venda, operador, resumo);
        aplicarReembolso(devolucao, pedido, valorReembolso, sessao, operador);
        aplicarCredito(devolucao, valorCredito, venda, operador, resumo);
        devolucoes.saveAndFlush(devolucao);
        return DevolucaoVendaResponseDTO.de(devolucao);
    }

    /** Abatimento prioritário da dívida da própria venda; compensação própria, sem recebimento. */
    private void aplicarAbatimentoDivida(DevolucaoVendaEntity devolucao, List<ContaReceberEntity> dividas,
            BigDecimal abatimento, UsuarioEntity operador, String resumo) {
        if (abatimento.signum() <= 0) return;
        var componente = new DevolucaoComponenteFinanceiroEntity(devolucao,
                TipoComponenteFinanceiroDevolucao.ABATIMENTO_DIVIDA, abatimento, null);
        devolucao.adicionarComponente(componente);
        componentesFinanceiros.saveAndFlush(componente); // Componente com id antes das compensações vinculadas.
        var restante = abatimento;
        for (var conta : dividas) {
            if (restante.signum() <= 0) break;
            var valor = restante.min(conta.getSaldo());
            if (valor.signum() <= 0) continue;
            conta.compensar(valor);
            contasReceber.saveAndFlush(conta);
            var chave = chaveDerivada("devolucao-abatimento", devolucao.getChaveRequisicao(), conta.getId());
            compensacoesDivida.saveAndFlush(new ContaReceberCompensacaoEntity(conta, componente, devolucao,
                    valor, operador, chave, resumo));
            restante = restante.subtract(valor);
        }
        if (restante.signum() > 0) throw new IllegalStateException("Saldo de dívida insuficiente para o abatimento.");
    }

    /** Restauração do crédito consumido pela venda original, vinculada ao consumo de origem; uma única vez. */
    private void aplicarRestauracao(DevolucaoVendaEntity devolucao, BigDecimal valorRestauracao,
            VendaEntity venda, UsuarioEntity operador, String resumo) {
        if (valorRestauracao.signum() <= 0) return;
        if (venda.getCliente() == null) throw new IllegalStateException("Restauração de crédito exige cliente identificado.");
        var componente = new DevolucaoComponenteFinanceiroEntity(devolucao,
                TipoComponenteFinanceiroDevolucao.RESTAURACAO_CREDITO, valorRestauracao, null);
        devolucao.adicionarComponente(componente);
        componentesFinanceiros.saveAndFlush(componente);
        var restaurado = creditoCliente.restaurarParcial(venda.getCliente(), venda, valorRestauracao,
                devolucao.getChaveRequisicao(), "credito-restauracao-devolucao", operador, resumo);
        if (restaurado.compareTo(valorRestauracao) != 0)
            throw new IllegalStateException("Crédito consumido insuficiente para a restauração da devolução.");
    }

    private void aplicarReembolso(DevolucaoVendaEntity devolucao, DevolucaoVendaRequestDTO pedido,
            BigDecimal valorReembolso, SessaoCaixaEntity sessao, UsuarioEntity operador) {
        if (valorReembolso.signum() <= 0) return;
        var meio = pedido.meioReembolso();
        var componente = new DevolucaoComponenteFinanceiroEntity(devolucao,
                TipoComponenteFinanceiroDevolucao.REEMBOLSO, valorReembolso, meio);
        devolucao.adicionarComponente(componente);
        componentesFinanceiros.saveAndFlush(componente);
        if (meio == MeioReembolsoDevolucao.DINHEIRO) {
            UUID chaveCaixa = chaveDerivada("devolucao-caixa", pedido.chaveRequisicao(), devolucao.getId());
            var movimentoCaixa = caixa.registrarReembolsoDevolucao(sessao, operador, chaveCaixa,
                    valorReembolso, "Reembolso da devolução " + devolucao.getId()
                            + " da venda " + devolucao.getVenda().getId());
            if (movimentoCaixa != null) devolucao.vincularMovimentacaoCaixa(movimentoCaixa.getId());
        } else {
            // Reembolso externo fica PENDENTE; nenhum efeito financeiro é reconhecido antes da confirmação.
            var externo = new ReembolsoExternoDevolucaoEntity(componente, operador);
            reembolsosExternos.saveAndFlush(externo);
            componente.vincularReembolsoExterno(externo);
        }
    }

    private void aplicarCredito(DevolucaoVendaEntity devolucao, BigDecimal valorCredito,
            VendaEntity venda, UsuarioEntity operador, String resumo) {
        if (valorCredito.signum() <= 0) return;
        var componente = new DevolucaoComponenteFinanceiroEntity(devolucao,
                TipoComponenteFinanceiroDevolucao.CREDITO, valorCredito, null);
        devolucao.adicionarComponente(componente);
        componentesFinanceiros.saveAndFlush(componente);
        var chave = chaveDerivada("credito-emissao", devolucao.getChaveRequisicao(), devolucao.getId());
        var evento = CreditoClienteEventoEntity.emissaoPorDevolucao(venda.getCliente(), devolucao, venda,
                valorCredito, operador, chave, resumo);
        creditoCliente.eventos().saveAndFlush(evento);
        componente.vincularEventoCredito(evento.getId());
        componentesFinanceiros.saveAndFlush(componente);
    }

    /** Confirmação efetiva de reembolso externo, manual e autorizada; aplicada uma única vez. */
    @Transactional
    public DevolucaoVendaResponseDTO confirmarReembolsoExterno(Long reembolsoId,
            ConfirmarReembolsoExternoRequestDTO pedido, UsuarioAutenticado autenticado) {
        var operador = vendas.bloquearOperador(autenticado.usuarioId(), autenticado.empresaId())
                .filter(u -> Boolean.TRUE.equals(u.getAtivo()) && Boolean.TRUE.equals(u.getEmpresa().getAtivo()))
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.FORBIDDEN, "Operador indisponível."));
        if (operador.getPerfil() != PerfilUsuario.ADMIN && operador.getPerfil() != PerfilUsuario.GERENTE)
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Somente ADMIN ou GERENTE pode confirmar reembolsos.");
        var reembolso = reembolsosExternos.buscarParaConfirmar(reembolsoId, autenticado.empresaId())
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Reembolso externo não encontrado."));
        em.refresh(reembolso);
        try {
            reembolso.confirmar(operador, pedido.evidencia());
        } catch (IllegalStateException e) {
            throw conflito(e.getMessage());
        }
        reembolsosExternos.saveAndFlush(reembolso);
        return consultar(reembolso.getComponente().getDevolucao().getId(), autenticado.empresaId());
    }

    private void validarPedido(DevolucaoVendaRequestDTO pedido, UsuarioAutenticado autenticado) {
        if (pedido == null || autenticado == null || pedido.vendaId() == null || pedido.chaveRequisicao() == null
                || pedido.motivo() == null || pedido.motivo().isBlank() || pedido.motivo().length() > 500
                || pedido.itens() == null || pedido.itens().isEmpty())
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Informe venda, motivo, chave e ao menos um item.");
        if (pedido.itens().stream().anyMatch(i -> i == null || i.itemVendaId() == null || i.quantidade() == null
                || i.quantidade().signum() <= 0 || i.quantidade().scale() > 3
                || i.quantidade().precision() - i.quantidade().scale() > 16 || i.condicao() == null)
                || pedido.itens().stream().map(DevolucaoVendaRequestDTO.Item::itemVendaId).distinct().count() != pedido.itens().size())
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Itens devem ser únicos e ter quantidade positiva e condição informada.");
        if (pedido.valorReembolso() != null && (pedido.valorReembolso().signum() < 0
                || pedido.valorReembolso().stripTrailingZeros().scale() > 2))
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Valor de reembolso inválido.");
        if (pedido.valorCredito() != null && (pedido.valorCredito().signum() < 0
                || pedido.valorCredito().stripTrailingZeros().scale() > 2))
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Valor de crédito inválido.");
        if (pedido.meioReembolso() != null && (pedido.valorReembolso() == null || pedido.valorReembolso().signum() <= 0))
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Meio de reembolso exige valor de reembolso positivo.");
    }

    private MovimentacaoEstoqueEntity validarHistoricoEstoque(ItemVendaEntity item, Long empresaId) {
        if (item.getComposicaoVersao() > 0 || !item.getComponentesConsumidos().isEmpty())
            throw conflito("Kit/Combo não pode ser devolvido nesta fase.");
        if (item.getControleEstoqueAplicado() == null)
            throw conflito("Histórico de controle de estoque insuficiente para este item.");
        if (Boolean.FALSE.equals(item.getControleEstoqueAplicado())) {
            if (item.getMovimentacaoEstoqueId() != null)
                throw conflito("Item sem controle de estoque possui baixa inesperada.");
            return null;
        }
        if (item.getMovimentacaoEstoqueId() == null)
            throw conflito("Baixa original do item não comprovada; devolução bloqueada.");
        var movimento = movimentosEstoque.findByIdAndEmpresaId(item.getMovimentacaoEstoqueId(), empresaId)
                .orElseThrow(() -> conflito("Saída original do item não encontrada para a empresa."));
        if (!Objects.equals(movimento.getProduto().getId(), item.getProduto().getId())
                || movimento.getTipo() != TipoMovimentacaoEstoque.SAIDA
                || movimento.getOrigem() != OrigemMovimentacaoEstoque.VENDA
                || movimento.getQuantidade().compareTo(item.getQuantidade()) != 0
                || movimento.getSaldoAnterior().subtract(movimento.getSaldoPosterior()).compareTo(movimento.getQuantidade()) != 0)
            throw conflito("Saída original incompatível com o item da venda.");
        return movimento;
    }

    private void validarNaoKit(ItemVendaEntity item) {
        if (item.getComposicaoVersao() > 0 || !item.getComponentesConsumidos().isEmpty()
                || item.getProduto().isComposto())
            throw conflito("Kit/Combo não pode ser devolvido nesta fase.");
    }

    private String resumo(DevolucaoVendaRequestDTO pedido) {
        try {
            String canonico = pedido.vendaId() + "|" + Objects.toString(pedido.sessaoCaixaId(), "") + "|"
                    + pedido.motivo().strip() + "|" + pedido.itens().stream()
                    .sorted(Comparator.comparing(DevolucaoVendaRequestDTO.Item::itemVendaId))
                    .map(i -> i.itemVendaId() + ":" + i.quantidade().stripTrailingZeros().toPlainString()
                            + ":" + i.condicao().name()).reduce((a, b) -> a + "|" + b).orElse("")
                    + "|" + Objects.toString(pedido.valorReembolso(), "") + "|"
                    + Objects.toString(pedido.meioReembolso(), "") + "|"
                    + Objects.toString(pedido.valorCredito(), "");
            return HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256")
                    .digest(canonico.getBytes(StandardCharsets.UTF_8)));
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException("SHA-256 indisponível.", e);
        }
    }

    private UUID chaveDerivada(String prefixo, UUID chave, Long id) {
        return UUID.nameUUIDFromBytes((prefixo + ":" + chave + ":" + id).getBytes(StandardCharsets.UTF_8));
    }

    private String motivoMovimento(Long vendaId, Long itemId, String motivo) {
        String texto = "Devolução da venda " + vendaId + ", item " + itemId + ": " + motivo.strip();
        return texto.length() <= 500 ? texto : texto.substring(0, 500);
    }

    private ResponseStatusException conflito(String mensagem) {
        return new ResponseStatusException(HttpStatus.CONFLICT, mensagem);
    }
}
