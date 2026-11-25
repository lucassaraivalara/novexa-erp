package br.com.novexa.erp.service;

import br.com.novexa.erp.dto.VendaResponseDTO;
import br.com.novexa.erp.entity.*;
import br.com.novexa.erp.repository.*;
import br.com.novexa.erp.security.UsuarioAutenticado;
import jakarta.persistence.EntityManager;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;
import java.util.*;

/**
 * Cancelamento integral: estoque, Pagamento, Caixa e lançamento financeiro na mesma transação.
 */
@Service
public class CancelamentoVendaService {
    @org.springframework.beans.factory.annotation.Autowired private CaixaOperacionalService caixaOperacional;
    private final VendaRepository vendas;
    private final MovimentacaoEstoqueRepository movimentos;
    private final MovimentacaoEstoqueService estoque;
    private final EntityManager em;
    private final PagamentoService pagamentos;
    private final LiquidacaoRecebivelService recebiveis;
    private final ContaReceberService contasReceber;
    private final ContaFinanceiraRepository contasFinanceiras;
    private final MovimentacaoFinanceiraRepository movimentosFinanceiros;
    private final DevolucaoVendaRepository devolucoes;
    private final CreditoClienteService creditoCliente;

    public CancelamentoVendaService(VendaRepository vendas, MovimentacaoEstoqueRepository movimentos,
            MovimentacaoEstoqueService estoque, EntityManager em, PagamentoService pagamentos, LiquidacaoRecebivelService recebiveis,
            ContaReceberService contasReceber, ContaFinanceiraRepository contasFinanceiras,
            MovimentacaoFinanceiraRepository movimentosFinanceiros, DevolucaoVendaRepository devolucoes,
            CreditoClienteService creditoCliente) {
        this.vendas = vendas; this.movimentos = movimentos; this.estoque = estoque; this.em = em; this.pagamentos = pagamentos;
        this.recebiveis = recebiveis;
        this.contasReceber = contasReceber;
        this.contasFinanceiras = contasFinanceiras;
        this.movimentosFinanceiros = movimentosFinanceiros;
        this.devolucoes = devolucoes;
        this.creditoCliente = creditoCliente;
    }

    @Transactional
    public VendaResponseDTO cancelarVendaFaturada(Long vendaId, UsuarioAutenticado autenticado) {
        // Mesma ordem do faturamento: operador, Venda, produtos em ordem de ID.
        var operador = vendas.bloquearOperador(autenticado.usuarioId(), autenticado.empresaId())
                .filter(u -> Boolean.TRUE.equals(u.getAtivo()) && Boolean.TRUE.equals(u.getEmpresa().getAtivo()))
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.FORBIDDEN, "Operador indisponível."));
        var venda = vendas.findByIdAndEmpresaIdWithLock(vendaId, autenticado.empresaId())
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Venda não encontrada."));
        em.refresh(venda);
        if (venda.getStatus() == StatusVenda.CANCELADA) return VendaResponseDTO.de(venda);
        if (venda.getStatus() != StatusVenda.FATURADA)
            throw conflito("Somente venda FATURADA pode ser cancelada.");
        if (devolucoes.existsByVendaIdAndEmpresaId(vendaId, autenticado.empresaId()))
            throw conflito("Venda com devolução confirmada não pode ser cancelada integralmente.");

        List<MovimentacaoEstoqueEntity> originais = new ArrayList<>();
        Set<Long> idsMovimentos = new HashSet<>();
        for (var item : venda.getItens()) {
            if (Boolean.FALSE.equals(item.getControleEstoqueAplicado())) {
                if (item.getMovimentacaoEstoqueId() != null || !item.getComponentesConsumidos().isEmpty())
                    throw conflito("Item sem controle de estoque com baixa inesperada. Revise o histórico da venda.");
                continue;
            }
            if(item.getComposicaoVersao()>0 && item.getComponentesConsumidos().isEmpty())
                throw conflito("Histórico de consumo do Kit/Combo incompleto. Cancelamento integral bloqueado.");
            // Ausência de baixa significa item vendido sem controle: não inventar entrada.
            if (item.getMovimentacaoEstoqueId() == null) continue;
            var original = movimentos.findById(item.getMovimentacaoEstoqueId())
                    .orElseThrow(() -> conflito("Saída original do item não encontrada."));
            if (!Objects.equals(original.getEmpresa().getId(), autenticado.empresaId())
                    || !Objects.equals(original.getProduto().getId(), item.getProduto().getId())
                    || original.getTipo() != TipoMovimentacaoEstoque.SAIDA
                    || original.getOrigem() != OrigemMovimentacaoEstoque.VENDA
                    || original.getQuantidade().signum() <= 0
                    || original.getQuantidade().compareTo(item.getQuantidade()) != 0
                    || original.getSaldoAnterior().subtract(original.getSaldoPosterior()).compareTo(original.getQuantidade()) != 0
                    || !idsMovimentos.add(original.getId()))
                throw conflito("Saída original incompatível com o item da venda.");
            originais.add(original);
        }
        var consumos = venda.getItens().stream().flatMap(i -> i.getComponentesConsumidos().stream()).toList();
        for (var consumo : consumos) {
            var original=movimentos.findById(consumo.movimentoId).orElseThrow(()->conflito("Consumo original do Kit/Combo nao encontrado."));
            if(!Objects.equals(consumo.empresaId,autenticado.empresaId()) || !Objects.equals(consumo.vendaId,vendaId)
                || !original.getEmpresa().getId().equals(autenticado.empresaId())
                || !original.getProduto().getId().equals(consumo.componente.getId())
                || original.getTipo()!=TipoMovimentacaoEstoque.SAIDA || original.getOrigem()!=OrigemMovimentacaoEstoque.VENDA
                || original.getQuantidade().compareTo(consumo.quantidade)!=0 || consumo.reversaoId!=null
                || !idsMovimentos.add(original.getId())) throw conflito("Consumo historico do Kit/Combo inconsistente; cancelamento integral bloqueado.");
            originais.add(original);
        }
        var idsProdutos = originais.stream().map(m -> m.getProduto().getId()).distinct().sorted().toList();
        if (!idsProdutos.isEmpty()) {
            var produtos = vendas.bloquearProdutos(autenticado.empresaId(), idsProdutos);
            if (produtos.size() != idsProdutos.size()) throw conflito("Produto indisponível para esta empresa.");
            // Itens/histórico podem ter carregado o saldo antes da aquisição do lock.
            produtos.forEach(em::refresh);
        }
        for (var original : originais) {
            var reversao=estoque.reverterSaidaVenda(original, operador.getId(),
                    "Cancelamento da venda " + venda.getId() + "; reversão da movimentação " + original.getId());
            consumos.stream().filter(c -> c.movimentoId.equals(original.getId())).forEach(c -> c.reversaoId=reversao.getId());
        }
        var direitos = contasReceber.bloquearDaVenda(venda);
        direitos.forEach(em::refresh);
        caixaOperacional.bloquearParaCancelamento(venda);
        {
            // Agregados antes dos destinos; uniao PIX/cartao/prazo em ordem de ID como nas transferencias.
            for (var id : movimentosFinanceiros.buscarDestinosCancelamentoVenda(vendaId, autenticado.empresaId())) {
                var conta = contasFinanceiras.buscarParaAlterar(id, autenticado.empresaId())
                        .orElseThrow(() -> conflito("Conta financeira historica indisponivel."));
                em.refresh(conta);
            }
        }
        recebiveis.cancelar(venda, operador);
        pagamentos.cancelarFaturamento(venda, operador);
        contasReceber.cancelarDaVenda(direitos, autenticado.empresaId(), operador.getId(), vendaId);
        creditoCliente.restaurarDaVendaCancelada(venda, operador);
        venda.setStatus(StatusVenda.CANCELADA);
        vendas.saveAndFlush(venda);
        return VendaResponseDTO.de(venda);
    }

    private ResponseStatusException conflito(String mensagem) {
        return new ResponseStatusException(HttpStatus.CONFLICT, mensagem);
    }
}
