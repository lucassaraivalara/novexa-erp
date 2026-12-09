package br.com.novexa.erp.service;

import br.com.novexa.erp.entity.*;
import br.com.novexa.erp.dto.EstadoEstoqueDTO;
import br.com.novexa.erp.exception.*;
import br.com.novexa.erp.repository.*;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;

@Service
public class MovimentacaoEstoqueService {
    @org.springframework.beans.factory.annotation.Autowired private ConsumoKitVendaRepository consumosKit;
    public record OrigemKit(Long vendaId,Long produtoCompostoId) { }
    @Transactional(readOnly=true)
    public Map<Long,OrigemKit> buscarVendasKitOrigem(Long empresa,Long produto,List<Long> ids) {
        Map<Long,OrigemKit> resultado=new HashMap<>();
        if(ids.isEmpty())return resultado;
        for(var linha:consumosKit.origens(empresa,produto,ids)) {
            var origem=new OrigemKit((Long)linha[2],(Long)linha[3]);
            if(ids.contains((Long)linha[0]))resultado.put((Long)linha[0],origem);
            if(linha[1]!=null&&ids.contains((Long)linha[1]))resultado.put((Long)linha[1],origem);
        }
        return resultado;
    }

    private static final BigDecimal ZERO = BigDecimal.ZERO;

    private final MovimentacaoEstoqueRepository movimentacaoRepository;
    private final ProdutoRepository produtoRepository;
    private final UsuarioRepository usuarioRepository;
    private final EmpresaRepository empresaRepository;
    private final EntradaMercadoriaRepository entradaRepository;

    public MovimentacaoEstoqueService(
            MovimentacaoEstoqueRepository movimentacaoRepository,
            ProdutoRepository produtoRepository,
            UsuarioRepository usuarioRepository,
            EmpresaRepository empresaRepository,
            EntradaMercadoriaRepository entradaRepository) {
        this.movimentacaoRepository = movimentacaoRepository;
        this.produtoRepository = produtoRepository;
        this.usuarioRepository = usuarioRepository;
        this.empresaRepository = empresaRepository;
        this.entradaRepository = entradaRepository;
    }

    @Transactional
    public MovimentacaoEstoqueEntity movimentar(
            Long empresaId,
            Long produtoId,
            Long usuarioId,
            TipoMovimentacaoEstoque tipo,
            OrigemMovimentacaoEstoque origem,
            BigDecimal quantidade,
            String motivo) {

        return movimentar(empresaId, produtoId, usuarioId, tipo, origem, quantidade, motivo, null, null);
    }

    @Transactional
    public MovimentacaoEstoqueEntity movimentar(
            Long empresaId,
            Long produtoId,
            Long usuarioId,
            TipoMovimentacaoEstoque tipo,
            OrigemMovimentacaoEstoque origem,
            BigDecimal quantidade,
            String motivo,
            BigDecimal saldoEsperado,
            Long ultimaMovimentacaoIdEsperada) {

        validarParametrosObrigatorios(empresaId, produtoId, usuarioId, tipo, origem, quantidade);
        if ((saldoEsperado == null) != (ultimaMovimentacaoIdEsperada == null) || (saldoEsperado != null && tipo != TipoMovimentacaoEstoque.AJUSTE))
            throw new org.springframework.web.server.ResponseStatusException(org.springframework.http.HttpStatus.BAD_REQUEST,
                    "A referência de estoque só pode ser enviada completa em um ajuste.");

        EmpresaEntity empresa = buscarEmpresa(empresaId);
        ProdutoEntity produto = buscarProdutoComLock(produtoId, empresaId);
        UsuarioEntity usuario = buscarUsuario(usuarioId, empresaId);

        if (!Boolean.TRUE.equals(produto.getAtivo()))
            throw new org.springframework.web.server.ResponseStatusException(org.springframework.http.HttpStatus.CONFLICT,
                    "Produto inativo. Reative o cadastro antes de registrar uma nova movimentação.");
        validarProdutoControlaEstoque(produto, tipo, quantidade);
        validarEmpresaUsuario(produto, usuario, empresa);

        if (saldoEsperado != null) {
            var estado = buscarEstadoEstoque(empresaId, produtoId);
            if (produto.getEstoqueAtual().compareTo(saldoEsperado) != 0
                    || !estado.ultimaMovimentacaoId().equals(ultimaMovimentacaoIdEsperada)) {
                throw new EstoqueDesatualizadoException(produto.getEstoqueAtual(), estado.ultimaMovimentacaoId());
            }
        }

        return aplicarMovimentacao(empresa, produto, usuario, tipo, origem, quantidade, motivo);
    }

    @Transactional(readOnly = true)
    public EstadoEstoqueDTO buscarEstadoEstoque(Long empresaId, Long produtoId) {
        return movimentacaoRepository.buscarEstadoEstoque(empresaId, produtoId)
                .map(estado -> new EstadoEstoqueDTO(estado.getSaldoAtual(), estado.getUltimaMovimentacaoId() == null ? 0L : estado.getUltimaMovimentacaoId()))
                .orElseThrow(() -> new ProdutoNotFoundException("Produto não encontrado."));
    }

    // Exclusivo do lote: produtos já bloqueados e validados na transação atômica do chamador.
    @Transactional(propagation = org.springframework.transaction.annotation.Propagation.MANDATORY)
    MovimentacaoEstoqueEntity ajustarLote(EmpresaEntity empresa, ProdutoEntity produto, UsuarioEntity usuario,
            BigDecimal saldoFinal, String motivo) {
        validarProdutoControlaEstoque(produto, TipoMovimentacaoEstoque.AJUSTE, saldoFinal);
        validarEmpresaUsuario(produto,usuario,empresa);
        return aplicarMovimentacao(empresa,produto,usuario,TipoMovimentacaoEstoque.AJUSTE,
                OrigemMovimentacaoEstoque.AJUSTE,saldoFinal,motivo);
    }

    // Exclusivo do núcleo de cancelamento, sob lock da Venda e na transação do chamador.
    // Reverte uma baixa histórica mesmo se o cadastro deixou de controlar estoque.
    @Transactional(propagation = org.springframework.transaction.annotation.Propagation.MANDATORY)
    MovimentacaoEstoqueEntity reverterSaidaVenda(MovimentacaoEstoqueEntity original,
            Long usuarioId, String motivo) {
        if (original.getTipo() != TipoMovimentacaoEstoque.SAIDA
                || original.getOrigem() != OrigemMovimentacaoEstoque.VENDA)
            throw new IllegalArgumentException("Somente uma saída de venda pode ser revertida.");
        Long empresaId = original.getEmpresa().getId();
        ProdutoEntity produto = buscarProdutoComLock(original.getProduto().getId(), empresaId);
        UsuarioEntity usuario = buscarUsuario(usuarioId, empresaId);
        validarEmpresaUsuario(produto, usuario, original.getEmpresa());
        return aplicarMovimentacao(original.getEmpresa(), produto, usuario, TipoMovimentacaoEstoque.ENTRADA,
                OrigemMovimentacaoEstoque.CANCELAMENTO, original.getQuantidade(), motivo);
    }

    // Retorno parcial de item faturado; o chamador valida a baixa hist?rica e mant?m a Venda bloqueada.
    @Transactional(propagation = org.springframework.transaction.annotation.Propagation.MANDATORY)
    MovimentacaoEstoqueEntity registrarDevolucao(MovimentacaoEstoqueEntity original,
            Long usuarioId, BigDecimal quantidade, String motivo) {
        if (original.getTipo() != TipoMovimentacaoEstoque.SAIDA
                || original.getOrigem() != OrigemMovimentacaoEstoque.VENDA
                || quantidade == null || quantidade.signum() <= 0
                || quantidade.compareTo(original.getQuantidade()) > 0)
            throw new IllegalArgumentException("Retorno de estoque incompat?vel com a sa?da original.");
        Long empresaId = original.getEmpresa().getId();
        ProdutoEntity produto = buscarProdutoComLock(original.getProduto().getId(), empresaId);
        UsuarioEntity usuario = buscarUsuario(usuarioId, empresaId);
        validarEmpresaUsuario(produto, usuario, original.getEmpresa());
        return aplicarMovimentacao(original.getEmpresa(), produto, usuario, TipoMovimentacaoEstoque.ENTRADA,
                OrigemMovimentacaoEstoque.DEVOLUCAO, quantidade, motivo);
    }

    private MovimentacaoEstoqueEntity aplicarMovimentacao(EmpresaEntity empresa, ProdutoEntity produto,
            UsuarioEntity usuario, TipoMovimentacaoEstoque tipo, OrigemMovimentacaoEstoque origem,
            BigDecimal quantidade, String motivo) {
        return aplicarMovimentacao(empresa, produto, usuario, tipo, origem, quantidade, motivo, false);
    }

    @Transactional(propagation = org.springframework.transaction.annotation.Propagation.MANDATORY)
    MovimentacaoEstoqueEntity movimentarSaidaVenda(Long empresaId, Long produtoId, Long usuarioId,
            BigDecimal quantidade, String motivo, boolean confirmado) {
        validarParametrosObrigatorios(empresaId, produtoId, usuarioId, TipoMovimentacaoEstoque.SAIDA,
                OrigemMovimentacaoEstoque.VENDA, quantidade);
        EmpresaEntity empresa = buscarEmpresa(empresaId);
        ProdutoEntity produto = buscarProdutoComLock(produtoId, empresaId);
        UsuarioEntity usuario = buscarUsuario(usuarioId, empresaId);
        validarProdutoControlaEstoque(produto);
        validarEmpresaUsuario(produto, usuario, empresa);
        return aplicarMovimentacao(empresa, produto, usuario, TipoMovimentacaoEstoque.SAIDA,
                OrigemMovimentacaoEstoque.VENDA, quantidade, motivo,
                confirmado && Boolean.TRUE.equals(empresa.getPermitirVendaEstoqueNegativo()));
    }

    private MovimentacaoEstoqueEntity aplicarMovimentacao(EmpresaEntity empresa, ProdutoEntity produto,
            UsuarioEntity usuario, TipoMovimentacaoEstoque tipo, OrigemMovimentacaoEstoque origem,
            BigDecimal quantidade, String motivo, boolean permitirNegativo) {
        BigDecimal saldoAnterior = produto.getEstoqueAtual();
        BigDecimal saldoPosterior = calcularSaldoPosterior(tipo, saldoAnterior, quantidade);

        if (!permitirNegativo) validarSaldoNaoNegativo(tipo, saldoPosterior, saldoAnterior, quantidade);

        produto.setEstoqueAtual(saldoPosterior);
        produtoRepository.save(produto);

        MovimentacaoEstoqueEntity movimentacao = criarMovimentacao(
                empresa, produto, usuario, tipo, origem, quantidade,
                saldoAnterior, saldoPosterior, motivo
        );

        movimentacao.setEstoqueInsuficienteConfirmado(permitirNegativo && saldoPosterior.signum() < 0);
        return movimentacaoRepository.save(movimentacao);
    }

    // Reversao historica sob lock da Entrada, inclusive apos inativacao/mudanca do cadastro.
    @Transactional(propagation = org.springframework.transaction.annotation.Propagation.MANDATORY)
    MovimentacaoEstoqueEntity reverterEntradaCompra(MovimentacaoEstoqueEntity original,
            Long usuarioId, String motivo) {
        if (original.getTipo() != TipoMovimentacaoEstoque.ENTRADA
                || original.getOrigem() != OrigemMovimentacaoEstoque.COMPRA)
            throw new IllegalArgumentException("Somente uma entrada de compra pode ser revertida.");
        Long empresaId = original.getEmpresa().getId();
        ProdutoEntity produto = buscarProdutoComLock(original.getProduto().getId(), empresaId);
        UsuarioEntity usuario = buscarUsuario(usuarioId, empresaId);
        validarEmpresaUsuario(produto, usuario, original.getEmpresa());
        return aplicarMovimentacao(original.getEmpresa(), produto, usuario, TipoMovimentacaoEstoque.SAIDA,
                OrigemMovimentacaoEstoque.CANCELAMENTO, original.getQuantidade(), motivo);
    }

    private void validarParametrosObrigatorios(
            Long empresaId, Long produtoId, Long usuarioId,
            TipoMovimentacaoEstoque tipo, OrigemMovimentacaoEstoque origem,
            BigDecimal quantidade) {

        if (empresaId == null) throw new IllegalArgumentException("Empresa é obrigatória.");
        if (produtoId == null) throw new IllegalArgumentException("Produto é obrigatório.");
        if (usuarioId == null) throw new IllegalArgumentException("Usuário é obrigatório.");
        if (tipo == null) throw new IllegalArgumentException("Tipo de movimentação é obrigatório.");
        if (origem == null) throw new IllegalArgumentException("Origem da movimentação é obrigatória.");
        if (quantidade == null) throw new IllegalArgumentException("Quantidade é obrigatória.");
        if (quantidade.compareTo(ZERO) <= 0 && tipo != TipoMovimentacaoEstoque.AJUSTE) {
            throw new IllegalArgumentException("Quantidade deve ser maior que zero.");
        }
        if (tipo == TipoMovimentacaoEstoque.AJUSTE && quantidade.compareTo(ZERO) < 0) {
            throw new IllegalArgumentException("Saldo ajustado não pode ser negativo.");
        }
    }

    private EmpresaEntity buscarEmpresa(Long empresaId) {
        return empresaRepository.findById(empresaId)
                .orElseThrow(() -> new EmpresaNotFoundException("Empresa não encontrada."));
    }

    private ProdutoEntity buscarProdutoComLock(Long produtoId, Long empresaId) {
        return produtoRepository.findByIdAndEmpresaIdWithLock(produtoId, empresaId)
                .orElseThrow(() -> new ProdutoNotFoundException(
                        "Produto não encontrado para a empresa informada."
                ));
    }

    private UsuarioEntity buscarUsuario(Long usuarioId, Long empresaId) {
        return usuarioRepository.findByIdAndEmpresaId(usuarioId, empresaId)
                .orElseThrow(() -> new UsuarioNotFoundException("Usuário não encontrado."));
    }

    private void validarProdutoControlaEstoque(ProdutoEntity produto) {
        if(produto.isComposto()) throw new ProdutoNaoControlaEstoqueException("Kit/Combo não recebe estoque físico. Movimente os componentes.");
        if (Boolean.FALSE.equals(produto.getControlaEstoque())) {
            throw new ProdutoNaoControlaEstoqueException(
                    "Produto não controla estoque. Movimentação não permitida."
            );
        }
    }

    private void validarProdutoControlaEstoque(ProdutoEntity produto, TipoMovimentacaoEstoque tipo, BigDecimal quantidade) {
        if (produto.isComposto()) {
            BigDecimal saldoResidual = produto.getEstoqueAtual() == null ? ZERO : produto.getEstoqueAtual();
            if (tipo == TipoMovimentacaoEstoque.AJUSTE) {
                if (saldoResidual.signum() == 0) {
                    throw new ProdutoNaoControlaEstoqueException("Kit/Combo não recebe estoque físico. Movimente os componentes.");
                }
                if (quantidade.signum() != 0) {
                    throw new ProdutoNaoControlaEstoqueException("Kit/Combo permite ajuste físico apenas para zerar o saldo residual (0).");
                }
            } else if (tipo == TipoMovimentacaoEstoque.SAIDA) {
                if (saldoResidual.signum() <= 0) {
                    throw new ProdutoNaoControlaEstoqueException("Kit/Combo não recebe estoque físico. Movimente os componentes.");
                }
            } else {
                throw new ProdutoNaoControlaEstoqueException("Kit/Combo não recebe estoque físico. Movimente os componentes.");
            }
        }
        if (Boolean.FALSE.equals(produto.getControlaEstoque())) {
            throw new ProdutoNaoControlaEstoqueException(
                    "Produto não controla estoque. Movimentação não permitida."
            );
        }
    }

    private void validarEmpresaUsuario(ProdutoEntity produto, UsuarioEntity usuario, EmpresaEntity empresa) {
        if (!Objects.equals(produto.getEmpresa().getId(), empresa.getId())) {
            throw new IllegalArgumentException("Produto não pertence à empresa informada.");
        }
        if (!Objects.equals(usuario.getEmpresa().getId(), empresa.getId())) {
            throw new IllegalArgumentException("Usuário não pertence à empresa informada.");
        }
    }

    private BigDecimal calcularSaldoPosterior(
            TipoMovimentacaoEstoque tipo,
            BigDecimal saldoAnterior,
            BigDecimal quantidade) {

        return switch (tipo) {
            case ENTRADA -> saldoAnterior.add(quantidade);
            case SAIDA -> saldoAnterior.subtract(quantidade);
            case AJUSTE -> quantidade;
        };
    }

    private void validarSaldoNaoNegativo(
            TipoMovimentacaoEstoque tipo,
            BigDecimal saldoPosterior,
            BigDecimal saldoAnterior,
            BigDecimal quantidade) {

        if (tipo == TipoMovimentacaoEstoque.SAIDA && saldoPosterior.compareTo(ZERO) < 0) {
            throw new EstoqueInsuficienteException(
                    String.format("Saldo insuficiente. Estoque atual: %s, quantidade solicitada: %s",
                            saldoAnterior, quantidade)
            );
        }
    }

    private MovimentacaoEstoqueEntity criarMovimentacao(
            EmpresaEntity empresa,
            ProdutoEntity produto,
            UsuarioEntity usuario,
            TipoMovimentacaoEstoque tipo,
            OrigemMovimentacaoEstoque origem,
            BigDecimal quantidade,
            BigDecimal saldoAnterior,
            BigDecimal saldoPosterior,
            String motivo) {

        MovimentacaoEstoqueEntity mov = new MovimentacaoEstoqueEntity();
        mov.setEmpresa(empresa);
        mov.setProduto(produto);
        mov.setUsuario(usuario);
        mov.setTipo(tipo);
        mov.setOrigem(origem);
        mov.setQuantidade(quantidade);
        mov.setSaldoAnterior(saldoAnterior);
        mov.setSaldoPosterior(saldoPosterior);
        mov.setMotivo(motivo);
        return mov;
    }

    @Transactional(readOnly = true)
    public org.springframework.data.domain.Page<MovimentacaoEstoqueEntity> listarPagina(Long empresaId, Long produtoId,
            TipoMovimentacaoEstoque tipo, OrigemMovimentacaoEstoque origem, java.time.LocalDate dataInicial,
            java.time.LocalDate dataFinal, int page, int size, String sort) {
        var pageable = br.com.novexa.erp.util.Paginacao.criar(page, size, sort,
                java.util.Set.of("id", "dataHora", "tipo", "origem", "quantidade"), org.springframework.data.domain.Sort.Direction.DESC);
        if (dataInicial != null && dataFinal != null && dataInicial.isAfter(dataFinal))
            throw br.com.novexa.erp.util.Paginacao.invalida("Periodo invalido.");
        produtoRepository.findByIdAndEmpresaId(produtoId, empresaId)
                .orElseThrow(() -> new ProdutoNotFoundException("Produto nao encontrado."));
        return movimentacaoRepository.listarPagina(empresaId, produtoId, tipo, origem,
                dataInicial == null ? null : dataInicial.atStartOfDay(),
                dataFinal == null ? null : dataFinal.plusDays(1).atStartOfDay(), pageable);
    }

    @Transactional(readOnly = true)
    public Map<Long, Long> buscarEntradasOrigem(Long empresaId, Long produtoId, List<Long> ids) {
        var entradasPorMovimento = new HashMap<Long, Long>();
        if (!ids.isEmpty()) entradaRepository.buscarVinculosMovimentacoes(empresaId, produtoId, ids).forEach(vinculo -> {
            if (vinculo.getMovimentacaoEstoqueId() != null)
                entradasPorMovimento.put(vinculo.getMovimentacaoEstoqueId(), vinculo.getEntradaId());
            if (vinculo.getMovimentacaoCancelamentoId() != null)
                entradasPorMovimento.put(vinculo.getMovimentacaoCancelamentoId(), vinculo.getEntradaId());
        });
        return entradasPorMovimento;
    }

    public List<MovimentacaoEstoqueEntity> buscarPorProduto(Long empresaId, Long produtoId) {
        return movimentacaoRepository.findByEmpresaIdAndProdutoIdOrderByDataHoraDesc(empresaId, produtoId);
    }
}
