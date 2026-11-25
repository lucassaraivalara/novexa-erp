package br.com.novexa.erp.service;

import br.com.novexa.erp.dto.*;
import br.com.novexa.erp.entity.*;
import br.com.novexa.erp.repository.*;
import br.com.novexa.erp.security.UsuarioAutenticado;
import jakarta.persistence.EntityManager;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.*;
import org.springframework.web.server.ResponseStatusException;
import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.util.*;

@Service
@Transactional
public class CaixaOperacionalService {
    private final CaixaRepository caixas;
    private final SessaoCaixaRepository sessoes;
    private final PagamentoRepository pagamentos;
    private final MovimentacaoCaixaRepository movimentos;
    private final UsuarioRepository usuarios;
    private final VendaRepository vendas;
    private final ConferenciaFechamentoCaixaRepository conferencias;
    private final AberturaCaixaOrigemRepository aberturasOrigem;
    private final EntityManager em;

    public CaixaOperacionalService(CaixaRepository caixas, SessaoCaixaRepository sessoes, PagamentoRepository pagamentos,
            MovimentacaoCaixaRepository movimentos, UsuarioRepository usuarios, VendaRepository vendas,
            ConferenciaFechamentoCaixaRepository conferencias, AberturaCaixaOrigemRepository aberturasOrigem, EntityManager em) {
        this.caixas = caixas; this.sessoes = sessoes; this.pagamentos = pagamentos; this.movimentos = movimentos;
        this.usuarios = usuarios; this.vendas = vendas; this.conferencias = conferencias;
        this.aberturasOrigem = aberturasOrigem; this.em = em;
    }

    @Transactional(readOnly = true)
    public List<SessaoCaixaAbertaDTO> abertas(Long empresaId) {
        return sessoes.findByEmpresaIdAndStatusOrderByDataAberturaAscIdAsc(empresaId, StatusSessaoCaixa.ABERTO)
                .stream().map(SessaoCaixaAbertaDTO::de).toList();
    }

    @Transactional(readOnly = true)
    public List<SessaoCaixaHistoricoDTO> fechadas(UsuarioAutenticado usuario) {
        return sessoes.findByEmpresaIdAndStatusOrderByDataFechamentoDescIdDesc(usuario.empresaId(), StatusSessaoCaixa.FECHADO)
                .stream().filter(sessao -> podeVer(sessao, usuario))
                .map(sessao -> SessaoCaixaHistoricoDTO.de(sessao, calcular(sessao))).toList();
    }

    @Transactional(readOnly = true)
    public void exigirAcessoLeitura(Long sessaoId, UsuarioAutenticado usuario) {
        var sessao = sessoes.buscarAcesso(sessaoId, usuario.empresaId()).orElseThrow(() ->
                new ResponseStatusException(HttpStatus.NOT_FOUND, "Sessão de Caixa não encontrada."));
        if (!podeVer(sessao.getStatus(), sessao.getUsuarioAberturaId(), usuario))
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Somente quem abriu o Caixa pode ver esta sessão.");
    }

    @Transactional(readOnly = true, isolation = Isolation.REPEATABLE_READ)
    public PainelSessaoCaixaDTO painel(Long sessaoId, UsuarioAutenticado usuario) {
        var sessao = lerResumo(sessaoId, usuario.empresaId());
        if (!podeVer(sessao.status(), sessao.usuarioId(), usuario))
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Somente quem abriu o Caixa pode ver esta sessão.");
        // Snapshot consistente entre resumo/timeline, sem bloquear as escritas.
        return new PainelSessaoCaixaDTO(calcular(sessao),
                movimentos.listarParaCaixa(sessaoId, usuario.empresaId()),
                vendas.listarTimelineCaixa(usuario.empresaId(), sessaoId));
    }

    @Transactional(readOnly = true)
    public SessaoCaixaDetalheDTO detalhe(Long sessaoId, UsuarioAutenticado usuario) {
        var sessao = sessoes.findByIdAndEmpresaId(sessaoId, usuario.empresaId()).orElseThrow(() ->
                new ResponseStatusException(HttpStatus.NOT_FOUND, "Sessão de Caixa não encontrada."));
        if (sessao.getStatus() != StatusSessaoCaixa.FECHADO)
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Sessão de Caixa ainda aberta.");
        if (!podeVer(sessao, usuario))
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Somente quem abriu o Caixa pode ver esta sessão.");
        var resumo = calcular(sessao);
        var eventos = new ArrayList<SessaoCaixaDetalheDTO.Evento>();
        eventos.add(new SessaoCaixaDetalheDTO.Evento("ABERTURA", sessao.getDataAbertura(), sessao.getSaldoInicial(), null, null,
                sessao.getUsuarioAbertura().getNomeUsuario(), false));
        for (var venda : vendas.findByEmpresaIdAndSessaoCaixaIdOrderByDataHoraAscIdAsc(usuario.empresaId(), sessaoId)) {
            eventos.add(new SessaoCaixaDetalheDTO.Evento(venda.getStatus() == StatusVenda.CANCELADA ? "VENDA_CANCELADA" : "VENDA",
                    venda.getDataHora(), venda.getTotal(), venda.getId(), null,
                    venda.getUsuario().getNomeUsuario(), true));
        }
        var chaveAbertura = chaveSaldoInicial(sessaoId);
        for (var movimento : movimentos.findBySessaoIdAndEmpresaIdOrderByIdAsc(sessaoId, usuario.empresaId())) {
            if (movimento.getTipo() == TipoMovimentacaoCaixa.VENDA ||
                    (movimento.getTipo() == TipoMovimentacaoCaixa.SUPRIMENTO
                            && chaveAbertura.equals(movimento.getChaveRequisicao()))) continue;
            eventos.add(new SessaoCaixaDetalheDTO.Evento(movimento.getTipo().name(), movimento.getDataHora(),
                    movimento.getValor(), movimento.getPagamento() == null ? null : movimento.getPagamento().getVenda().getId(),
                    movimento.getObservacao(), movimento.getUsuario().getNomeUsuario(),
                    movimento.getTipo() == TipoMovimentacaoCaixa.VENDA || movimento.getTipo() == TipoMovimentacaoCaixa.ESTORNO_VENDA));
        }
        eventos.add(new SessaoCaixaDetalheDTO.Evento("FECHAMENTO", sessao.getDataFechamento(), sessao.getSaldoFinal(), null, null,
                sessao.getUsuarioFechamento() == null ? null : sessao.getUsuarioFechamento().getNomeUsuario(), false));
        eventos.sort(Comparator.comparing(SessaoCaixaDetalheDTO.Evento::dataHora));

        var origemOpt = aberturasOrigem.findBySessaoId(sessaoId);
        ComposicaoAberturaDTO composicao = origemOpt.map(o -> new ComposicaoAberturaDTO(
                o.getValorTrocoHerdado(),
                o.getSessaoOrigemTroco() != null ? o.getSessaoOrigemTroco().getId() : null,
                o.getSessaoOrigemTroco() != null ? o.getSessaoOrigemTroco().getDataFechamento() : null,
                o.getValorRetiradoCofre(),
                o.getContaCofre() != null ? o.getContaCofre().getId() : null,
                o.getContaCofre() != null ? o.getContaCofre().getNome() : null,
                o.getMovimentoFinanceiro() != null ? o.getMovimentoFinanceiro().getId() : null,
                o.getValorAporteExterno(),
                o.getObservacaoAporte(),
                o.getUsuario().getNomeUsuario(),
                o.getDataCriacao()
        )).orElse(null);

        return new SessaoCaixaDetalheDTO(SessaoCaixaHistoricoDTO.de(sessao, resumo), resumo,
                sessao.getModalidadeConferencia(), sessao.getObservacaoFechamento(),
                conferencias.findBySessaoIdAndEmpresaIdOrderByIdAsc(sessaoId, usuario.empresaId()).stream()
                        .map(ConferenciaFechamentoCaixaDTO::de).toList(), eventos, composicao);
    }

    private boolean podeVer(SessaoCaixaEntity sessao, UsuarioAutenticado usuario) {
        return podeVer(sessao.getStatus(), sessao.getUsuarioAbertura().getId(), usuario);
    }

    private boolean podeVer(StatusSessaoCaixa status, Long usuarioAberturaId, UsuarioAutenticado usuario) {
        return status != StatusSessaoCaixa.FECHADO || usuario.perfil() == PerfilUsuario.ADMIN
                || usuario.perfil() == PerfilUsuario.GERENTE
                || usuarioAberturaId.equals(usuario.usuarioId());
    }

    // Venda, movimentação manual e fechamento compartilham o lock desta sessão.
    @Transactional(propagation = Propagation.MANDATORY)
    public SessaoCaixaEntity bloquear(Long sessaoId, Long empresaId) {
        var sessao = sessoes.bloquear(sessaoId, empresaId).orElseThrow(() ->
                new ResponseStatusException(HttpStatus.NOT_FOUND, "Sessão de Caixa não encontrada."));
        em.refresh(sessao);
        return sessao;
    }

    @Transactional(propagation = Propagation.MANDATORY)
    public SessaoCaixaEntity resolverSessao(Long id, Long empresaId, Long usuarioId) {
        if (id == null) {
            var abertas = sessoes.findByEmpresaIdAndUsuarioAberturaIdAndStatus(empresaId, usuarioId, StatusSessaoCaixa.ABERTO);
            if (abertas.isEmpty()) throw conflito("Abra uma sessão de Caixa antes de faturar a venda.");
            if (abertas.size() != 1) throw conflito("Há mais de uma sessão aberta para este operador. Informe sessaoCaixaId.");
            id = abertas.getFirst().getId();
        }
        var referencia = sessoes.findByIdAndEmpresaId(id, empresaId).orElseThrow(() ->
                new ResponseStatusException(HttpStatus.NOT_FOUND, "Sessão de Caixa não encontrada."));
        if (!referencia.getUsuarioAbertura().getId().equals(usuarioId))
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "A sessão de Caixa deve pertencer ao operador autenticado.");
        caixas.buscarComLock(referencia.getCaixa().getId(), empresaId).orElseThrow(() ->
                new ResponseStatusException(HttpStatus.NOT_FOUND, "Caixa não encontrado."));
        var sessao = bloquear(id, empresaId);
        exigirAberta(sessao);
        return sessao;
    }

    @Transactional(propagation = Propagation.MANDATORY)
    public void registrarVenda(PagamentoEntity pagamento) {
        if (pagamento.getFormaPagamento() != FormaPagamento.DINHEIRO) return;
        var sessao = pagamento.getVenda().getSessaoCaixa();
        exigirAberta(sessao);
        UUID chave = UUID.nameUUIDFromBytes(("pagamento:" + pagamento.getId()).getBytes(StandardCharsets.UTF_8));
        movimentos.saveAndFlush(new MovimentacaoCaixaEntity(sessao, pagamento.getUsuario(), pagamento,
                chave, TipoMovimentacaoCaixa.VENDA, pagamento.getValor(), null));
    }

    @Transactional(propagation = Propagation.MANDATORY)
    public MovimentacaoCaixaEntity registrarReembolsoDevolucao(SessaoCaixaEntity sessao,
            UsuarioEntity operador, UUID chave, BigDecimal valor, String observacao) {
        exigirAberta(sessao);
        if (!Objects.equals(sessao.getEmpresa().getId(), operador.getEmpresa().getId())
                || !Objects.equals(sessao.getUsuarioAbertura().getId(), operador.getId())
                || chave == null || valor == null || valor.signum() < 0 || valor.scale() > 2)
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Sess?o, operador ou valor do reembolso incompat?vel.");
        if (valor.signum() == 0) return null;
        if (calcular(sessao).saldoEsperadoDinheiro().compareTo(valor) < 0)
            throw conflito("Saldo em dinheiro insuficiente para o reembolso.");
        return movimentos.saveAndFlush(new MovimentacaoCaixaEntity(sessao, operador, null, chave,
                TipoMovimentacaoCaixa.REEMBOLSO_DEVOLUCAO, valor, observacao));
    }

    @Transactional(propagation = Propagation.MANDATORY)
    public void registrarSaldoInicial(SessaoCaixaEntity sessao, UsuarioEntity usuario, BigDecimal valor) {
        UUID chave = chaveSaldoInicial(sessao.getId());
        movimentos.save(new MovimentacaoCaixaEntity(sessao, usuario, null, chave,
                TipoMovimentacaoCaixa.SUPRIMENTO, valor, "Saldo inicial / Abertura de caixa"));
    }

    @Transactional(propagation = Propagation.MANDATORY)
    public void reverterVenda(VendaEntity venda, List<PagamentoEntity> registros, UsuarioEntity operador) {
        // Vendas anteriores à sessão operacional não tiveram entrada física neste domínio.
        if (venda.getSessaoCaixa() == null) return;
        var sessao = bloquear(venda.getSessaoCaixa().getId(), venda.getEmpresa().getId());
        exigirAberta(sessao);
        for (var pagamento : registros) {
            if (pagamento.getFormaPagamento() != FormaPagamento.DINHEIRO) continue;
            var original = movimentos.findByPagamentoIdAndTipoAndSessaoIdAndEmpresaId(pagamento.getId(),
                    TipoMovimentacaoCaixa.VENDA, sessao.getId(), venda.getEmpresa().getId())
                    .orElseThrow(() -> conflito("Entrada original de dinheiro não encontrada."));
            if (original.getValor().compareTo(pagamento.getValor()) != 0)
                throw conflito("Entrada original incompatível com o pagamento.");
            var anterior = movimentos.findByPagamentoIdAndTipoAndSessaoIdAndEmpresaId(pagamento.getId(),
                    TipoMovimentacaoCaixa.ESTORNO_VENDA, sessao.getId(), venda.getEmpresa().getId());
            if (anterior.isPresent()) throw conflito("Pagamento já possui estorno de Caixa.");
            UUID chave = UUID.nameUUIDFromBytes(("estorno-pagamento:" + pagamento.getId()).getBytes(StandardCharsets.UTF_8));
            movimentos.save(new MovimentacaoCaixaEntity(sessao, operador, pagamento, chave,
                    TipoMovimentacaoCaixa.ESTORNO_VENDA, original.getValor(),
                    "Cancelamento da venda " + venda.getId() + "; estorno do movimento " + original.getId()));
        }
    }

    public MovimentacaoCaixaResponseDTO movimentar(Long sessaoId, MovimentacaoCaixaRequestDTO pedido,
            UsuarioAutenticado autenticado) {
        if (pedido.chaveRequisicao() == null || pedido.tipo() == null || (pedido.tipo() != TipoMovimentacaoCaixa.SUPRIMENTO && pedido.tipo() != TipoMovimentacaoCaixa.SANGRIA)
                || pedido.valor() == null || pedido.valor().signum() <= 0 || pedido.valor().scale() > 2
                || pedido.valor().precision() - pedido.valor().scale() > 12
                || (pedido.observacao() != null && pedido.observacao().length() > 500))
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Informe SUPRIMENTO ou SANGRIA e valor positivo com até duas casas decimais.");
        var usuario = usuarios.findByIdAndEmpresaId(autenticado.usuarioId(), autenticado.empresaId())
                .filter(u -> Boolean.TRUE.equals(u.getAtivo()) && Boolean.TRUE.equals(u.getEmpresa().getAtivo()))
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.FORBIDDEN, "Operador indisponível."));
        var sessao = bloquear(sessaoId, autenticado.empresaId());
        var existente = movimentos.findBySessaoIdAndEmpresaIdAndChaveRequisicao(sessaoId, autenticado.empresaId(), pedido.chaveRequisicao());
        if (existente.isPresent()) {
            var m = existente.get();
            if (m.getTipo() != pedido.tipo() || m.getValor().compareTo(pedido.valor()) != 0
                    || !Objects.equals(m.getObservacao(), pedido.observacao())
                    || !m.getUsuario().getId().equals(usuario.getId()))
                throw conflito("Chave de requisição já utilizada com outros dados.");
            return MovimentacaoCaixaResponseDTO.de(m);
        }
        exigirAberta(sessao);
        if (pedido.tipo() == TipoMovimentacaoCaixa.SANGRIA
                && calcular(sessao).saldoEsperadoDinheiro().compareTo(pedido.valor()) < 0)
            throw conflito("Saldo em dinheiro insuficiente para sangria.");
        return MovimentacaoCaixaResponseDTO.de(movimentos.saveAndFlush(new MovimentacaoCaixaEntity(
                sessao, usuario, null, pedido.chaveRequisicao(), pedido.tipo(), pedido.valor(), pedido.observacao())));
    }

    @Transactional(readOnly = true, isolation = Isolation.REPEATABLE_READ)
    public ResumoSessaoCaixaDTO resumo(Long sessaoId, Long empresaId) {
        return calcular(lerResumo(sessaoId, empresaId));
    }

    @Transactional(readOnly = true)
    public List<MovimentacaoCaixaResponseDTO> listarMovimentos(Long sessaoId, Long empresaId) {
        if (!sessoes.existsByIdAndEmpresaId(sessaoId, empresaId))
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Sessão de Caixa não encontrada.");
        return movimentos.listarParaCaixa(sessaoId, empresaId);
    }

    @Transactional(propagation = Propagation.MANDATORY)
    public ResumoSessaoCaixaDTO calcular(SessaoCaixaEntity sessao) {
        return calcular(new DadosResumo(sessao.getId(), sessao.getEmpresa().getId(), sessao.getCaixa().getId(),
                sessao.getStatus(), sessao.getSaldoInicial(), sessao.getSaldoFinal(), sessao.getCaixa().getDescricao(),
                sessao.getDataAbertura(), sessao.getUsuarioAbertura().getId(), sessao.getUsuarioAbertura().getNomeUsuario()));
    }

    private record DadosResumo(Long id, Long empresaId, Long caixaId, StatusSessaoCaixa status,
            BigDecimal saldoInicial, BigDecimal saldoFinal, String descricaoCaixa,
            java.time.LocalDateTime dataAbertura, Long usuarioId, String usuarioNome) { }

    private DadosResumo lerResumo(Long id, Long empresaId) {
        var s = sessoes.buscarResumoLeitura(id, empresaId).orElseThrow(() ->
                new ResponseStatusException(HttpStatus.NOT_FOUND, "Sessão de Caixa não encontrada."));
        return new DadosResumo(s.getId(), s.getEmpresaId(), s.getCaixaId(), s.getStatus(), s.getSaldoInicial(),
                s.getSaldoFinal(), s.getDescricaoCaixa(), s.getDataAbertura(), s.getUsuarioAberturaId(), s.getUsuarioAberturaNome());
    }

    private ResumoSessaoCaixaDTO calcular(DadosResumo sessao) {
        var registros = pagamentos.resumirParaCaixa(sessao.empresaId(), sessao.id());
        Map<Long, ResumoSessaoCaixaDTO.TotalForma> porForma = new LinkedHashMap<>();
        Map<String, ResumoSessaoCaixaDTO.TotalConfiguracao> porConfiguracao = new LinkedHashMap<>();
        BigDecimal total = BigDecimal.ZERO;
        for (var p : registros) {
            if (p.getStatus() == StatusPagamento.CANCELADO) continue;
            total = total.add(p.getValor());
            Long configId=p.getConfiguracaoId();
            String chave=configId==null?"f:"+p.getFormaId():"c:"+configId;
            var grupo=porConfiguracao.get(chave);
            String nome=grupo!=null?grupo.descricao():p.getConfiguracaoNomeExibicao()!=null?p.getConfiguracaoNomeExibicao():p.getFormaPagamento().name();
            String tipoConfig=p.getConfiguracaoTipo()!=null?p.getConfiguracaoTipo().name():p.getFormaTipo().name();
            porConfiguracao.put(chave,new ResumoSessaoCaixaDTO.TotalConfiguracao(configId,p.getFormaId(),nome,tipoConfig,
                    p.getValor().add(grupo==null?BigDecimal.ZERO:grupo.total())));
            var anterior = porForma.get(p.getFormaId());
            String tipo = switch (p.getFormaPagamento()) {
                case DINHEIRO -> "DINHEIRO"; case PIX -> "PIX";
                case CARTAO_DEBITO -> "DEBITO"; case CARTAO_CREDITO -> "CREDITO";
            };
            porForma.put(p.getFormaId(), new ResumoSessaoCaixaDTO.TotalForma(p.getFormaId(),
                    p.getFormaDescricao(), tipo, p.getValor().add(anterior == null ? BigDecimal.ZERO : anterior.total())));
        }
        BigDecimal dinheiro = BigDecimal.ZERO, suprimentos = BigDecimal.ZERO, sangrias = BigDecimal.ZERO;
        var chaveAbertura = chaveSaldoInicial(sessao.id());
        for (var m : movimentos.resumirParaCaixa(sessao.id(), sessao.empresaId())) {
            if (m.getTipo() == TipoMovimentacaoCaixa.SUPRIMENTO
                    && chaveAbertura.equals(m.getChaveRequisicao())) continue;
            switch (m.getTipo()) {
                case VENDA -> dinheiro = dinheiro.add(m.getValor());
                case ESTORNO_VENDA -> dinheiro = dinheiro.subtract(m.getValor());
                case REEMBOLSO_DEVOLUCAO -> dinheiro = dinheiro.subtract(m.getValor());
                case SUPRIMENTO -> suprimentos = suprimentos.add(m.getValor());
                case SANGRIA -> sangrias = sangrias.add(m.getValor());
            }
        }
        var esperado = sessao.saldoInicial().add(dinheiro).add(suprimentos).subtract(sangrias);
        return new ResumoSessaoCaixaDTO(sessao.id(), sessao.caixaId(), sessao.status(),
                sessao.saldoInicial(), total, List.copyOf(porForma.values()), suprimentos, sangrias,
            esperado, sessao.saldoFinal(), sessao.saldoFinal() == null ? null : sessao.saldoFinal().subtract(esperado),
            sessao.descricaoCaixa(), sessao.dataAbertura(),
            new ResumoSessaoCaixaDTO.Operador(sessao.usuarioId(), sessao.usuarioNome()), List.copyOf(porConfiguracao.values()));
    }

    @Transactional(propagation = Propagation.MANDATORY)
    public void bloquearParaCancelamento(VendaEntity venda) {
        if (venda.getSessaoCaixa() == null) return;
        caixas.buscarComLock(venda.getSessaoCaixa().getCaixa().getId(), venda.getEmpresa().getId())
                .orElseThrow(() -> conflito("Caixa indisponível."));
        exigirAberta(bloquear(venda.getSessaoCaixa().getId(), venda.getEmpresa().getId()));
    }

    public static UUID chaveSaldoInicial(Long sessaoId) {
        return UUID.nameUUIDFromBytes(("saldo-inicial:" + sessaoId).getBytes(StandardCharsets.UTF_8));
    }

    private void exigirAberta(SessaoCaixaEntity sessao) {
        if (sessao == null || sessao.getStatus() != StatusSessaoCaixa.ABERTO)
            throw conflito("Sessão de Caixa fechada.");
    }
    private ResponseStatusException conflito(String mensagem) {
        return new ResponseStatusException(HttpStatus.CONFLICT, mensagem);
    }
}
