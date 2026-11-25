package br.com.novexa.erp.service;

import br.com.novexa.erp.entity.CreditoClienteEventoEntity;
import br.com.novexa.erp.entity.TipoEventoCreditoCliente;
import br.com.novexa.erp.entity.UsuarioEntity;
import br.com.novexa.erp.entity.VendaEntity;
import br.com.novexa.erp.repository.CreditoClienteEventoRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.UUID;

/** Ledger de crédito do cliente; saldo sempre derivado dos eventos imutáveis. */
@Service
public class CreditoClienteService {
    private final CreditoClienteEventoRepository eventos;

    public CreditoClienteService(CreditoClienteEventoRepository eventos) {
        this.eventos = eventos;
    }

    public BigDecimal saldoDisponivel(Long clienteId, Long empresaId) {
        return eventos.saldoDisponivel(clienteId, empresaId);
    }

    public CreditoClienteEventoRepository eventos() { return eventos; }

    /**
     * Consome saldo como pagamento da venda destinatária, dentro da transação de faturamento.
     * Serializa por cliente (lock dos eventos); saldo nunca fica negativo; consumo vinculado
     * ao crédito de origem e à venda. Não cria ingresso financeiro, recebível ou receita.
     */
    @Transactional(propagation = Propagation.MANDATORY)
    public void consumir(br.com.novexa.erp.entity.ClienteEntity cliente, VendaEntity vendaDestino,
            BigDecimal valor, UsuarioEntity operador, UUID chaveRequisicao, String resumoRequisicao) {
        if (valor == null || valor.signum() <= 0) return;
        if (cliente == null) throw new IllegalStateException("Crédito do cliente exige cliente identificado na venda.");
        var empresaId = cliente.getEmpresa().getId();
        var todos = eventos.bloquearEventos(cliente.getId(), empresaId);
        if (saldoDerivado(todos).compareTo(valor) < 0)
            throw new IllegalStateException("Saldo de crédito insuficiente para o cliente.");
        var restante = valor;
        for (var origem : todos) {
            if (restante.signum() <= 0) break;
            if (origem.getTipo() != TipoEventoCreditoCliente.EMISSAO
                    && origem.getTipo() != TipoEventoCreditoCliente.RESTAURACAO) continue;
            var disponivelOrigem = disponivelDaOrigem(origem, todos);
            if (disponivelOrigem.signum() <= 0) continue;
            var uso = restante.min(disponivelOrigem);
            var chave = chaveDerivada("credito-consumo", chaveRequisicao, origem.getId());
            if (!eventos.existsByEmpresaIdAndChaveRequisicao(empresaId, chave)) {
                eventos.saveAndFlush(CreditoClienteEventoEntity.consumo(cliente, vendaDestino, origem,
                        uso, operador, chave, resumoRequisicao));
            }
            restante = restante.subtract(uso);
        }
        if (restante.signum() > 0) throw new IllegalStateException("Saldo de crédito insuficiente para o cliente.");
    }

    /** Crédito consumido pela venda ainda não restaurado (para cálculo de devolução). */
    public BigDecimal consumidoPendenteDaVenda(VendaEntity venda) {
        if (venda.getCliente() == null) return BigDecimal.ZERO.setScale(2);
        var lista = eventos.consumosERestauracoesDaVenda(venda.getId(), venda.getEmpresa().getId());
        var pendente = BigDecimal.ZERO.setScale(2);
        for (var consumo : lista) {
            if (consumo.getTipo() != TipoEventoCreditoCliente.CONSUMO) continue;
            pendente = pendente.add(consumo.getValor()).subtract(restoradoDo(consumo, lista));
        }
        return pendente.max(BigDecimal.ZERO.setScale(2));
    }

    /** Restaura, uma única vez, todo o crédito consumido pela venda cancelada. */
    @Transactional(propagation = Propagation.MANDATORY)
    public void restaurarDaVendaCancelada(VendaEntity venda, UsuarioEntity operador) {
        if (venda.getCliente() == null) return;
        var empresaId = venda.getEmpresa().getId();
        var lista = eventos.consumosERestauracoesDaVenda(venda.getId(), empresaId);
        for (var consumo : lista) {
            if (consumo.getTipo() != TipoEventoCreditoCliente.CONSUMO) continue;
            var pendente = consumo.getValor().subtract(restoradoDo(consumo, lista));
            if (pendente.signum() <= 0) continue;
            var chave = chaveDerivada("credito-restauracao-cancelamento", consumo.getChaveRequisicao(), consumo.getId());
            if (eventos.existsByEmpresaIdAndChaveRequisicao(empresaId, chave)) continue;
            eventos.saveAndFlush(CreditoClienteEventoEntity.restauracao(venda.getCliente(), venda, consumo,
                    pendente, operador, chave, "cancelamento da venda " + venda.getId()));
        }
    }

    /** Restaura o valor informado, consumindo os eventos de origem em ordem de id; retorna o total restaurado. */
    @Transactional(propagation = Propagation.MANDATORY)
    public BigDecimal restaurarParcial(br.com.novexa.erp.entity.ClienteEntity cliente, VendaEntity vendaDestino,
            BigDecimal valor, UUID chaveRequisicao, String prefixoChave, UsuarioEntity operador, String resumoRequisicao) {
        if (valor == null || valor.signum() <= 0) return BigDecimal.ZERO.setScale(2);
        if (cliente == null) throw new IllegalStateException("Restauração exige cliente identificado.");
        var empresaId = cliente.getEmpresa().getId();
        var todos = eventos.bloquearEventos(cliente.getId(), empresaId);
        var restante = valor;
        var restaurado = BigDecimal.ZERO.setScale(2);
        for (var consumo : todos) {
            if (restante.signum() <= 0) break;
            if (consumo.getTipo() != TipoEventoCreditoCliente.CONSUMO
                    || !java.util.Objects.equals(consumo.getVendaDestino() == null ? null : consumo.getVendaDestino().getId(), vendaDestino.getId()))
                continue;
            var pendente = consumo.getValor().subtract(restoradoDo(consumo, todos));
            if (pendente.signum() <= 0) continue;
            var uso = restante.min(pendente);
            var chave = chaveDerivada(prefixoChave, chaveRequisicao, consumo.getId());
            if (!eventos.existsByEmpresaIdAndChaveRequisicao(empresaId, chave)) {
                eventos.saveAndFlush(CreditoClienteEventoEntity.restauracao(cliente, vendaDestino, consumo,
                        uso, operador, chave, resumoRequisicao));
            }
            restaurado = restaurado.add(uso);
            restante = restante.subtract(uso);
        }
        return restaurado;
    }

    private BigDecimal saldoDerivado(List<CreditoClienteEventoEntity> todos) {
        return todos.stream().map(e -> e.getTipo() == TipoEventoCreditoCliente.EMISSAO
                        || e.getTipo() == TipoEventoCreditoCliente.RESTAURACAO
                        ? e.getValor() : e.getValor().negate())
                .reduce(BigDecimal.ZERO.setScale(2), BigDecimal::add);
    }

    private BigDecimal disponivelDaOrigem(CreditoClienteEventoEntity origem, List<CreditoClienteEventoEntity> todos) {
        var consumido = BigDecimal.ZERO.setScale(2);
        var restaurado = BigDecimal.ZERO.setScale(2);
        for (var e : todos) {
            if (e.getEventoOrigem() == null || !e.getEventoOrigem().getId().equals(origem.getId())) continue;
            if (e.getTipo() == TipoEventoCreditoCliente.CONSUMO) consumido = consumido.add(e.getValor());
            else if (e.getTipo() == TipoEventoCreditoCliente.RESTAURACAO) restaurado = restaurado.add(e.getValor());
        }
        return origem.getValor().subtract(consumido).add(restaurado);
    }

    private BigDecimal restoradoDo(CreditoClienteEventoEntity consumo, List<CreditoClienteEventoEntity> todos) {
        var restaurado = BigDecimal.ZERO.setScale(2);
        for (var e : todos) {
            if (e.getTipo() == TipoEventoCreditoCliente.RESTAURACAO && e.getEventoOrigem() != null
                    && e.getEventoOrigem().getId().equals(consumo.getId()))
                restaurado = restaurado.add(e.getValor());
        }
        return restaurado;
    }

    private UUID chaveDerivada(String prefixo, UUID chave, Long id) {
        return UUID.nameUUIDFromBytes((prefixo + ":" + chave + ":" + id).getBytes(StandardCharsets.UTF_8));
    }
}
