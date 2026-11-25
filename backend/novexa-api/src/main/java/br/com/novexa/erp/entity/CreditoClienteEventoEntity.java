package br.com.novexa.erp.entity;

import br.com.novexa.erp.time.TempoNovexa;
import jakarta.persistence.*;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.UUID;

@Entity
@Table(name = "credito_cliente_eventos", uniqueConstraints = {
        @UniqueConstraint(name = "uk_cred_cli_id_empresa", columnNames = {"id", "empresa_id"}),
        @UniqueConstraint(name = "uk_cred_cli_chave", columnNames = {"empresa_id", "chave_requisicao"})
}, indexes = @Index(name = "idx_cred_cli_cliente", columnList = "empresa_id,cliente_id,data_hora"))
public class CreditoClienteEventoEntity {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY) private Long id;
    @ManyToOne(optional = false, fetch = FetchType.LAZY)
    @JoinColumn(name = "empresa_id", nullable = false, updatable = false) private EmpresaEntity empresa;
    @ManyToOne(optional = false, fetch = FetchType.LAZY)
    @JoinColumn(name = "cliente_id", nullable = false, updatable = false) private ClienteEntity cliente;
    @Enumerated(EnumType.STRING) @Column(nullable = false, length = 20) private TipoEventoCreditoCliente tipo;
    @Column(nullable = false, precision = 19, scale = 2) private BigDecimal valor;
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "devolucao_id", updatable = false) private DevolucaoVendaEntity devolucao;
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "venda_origem_id", updatable = false) private VendaEntity vendaOrigem;
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "venda_destino_id", updatable = false) private VendaEntity vendaDestino;
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "evento_origem_id", updatable = false) private CreditoClienteEventoEntity eventoOrigem;
    @Column(name = "chave_requisicao", nullable = false, updatable = false) private UUID chaveRequisicao;
    @Column(name = "resumo_requisicao", nullable = false, updatable = false, length = 64) private String resumoRequisicao;
    @Column(name = "data_hora", nullable = false, updatable = false) private LocalDateTime dataHora;
    @ManyToOne(optional = false, fetch = FetchType.LAZY)
    @JoinColumn(name = "operador_id", nullable = false, updatable = false) private UsuarioEntity operador;

    protected CreditoClienteEventoEntity() { }
    private static CreditoClienteEventoEntity base(ClienteEntity cliente, TipoEventoCreditoCliente tipo,
            BigDecimal valor, UsuarioEntity operador, UUID chaveRequisicao, String resumoRequisicao) {
        if (cliente == null) throw new IllegalArgumentException("Evento de crédito exige cliente identificado.");
        if (valor == null || valor.signum() <= 0 || valor.stripTrailingZeros().scale() > 2)
            throw new IllegalArgumentException("Valor de crédito inválido.");
        var evento = new CreditoClienteEventoEntity();
        evento.empresa = cliente.getEmpresa();
        evento.cliente = cliente; evento.tipo = tipo; evento.valor = valor;
        evento.operador = operador; evento.chaveRequisicao = chaveRequisicao;
        evento.resumoRequisicao = resumoRequisicao; evento.dataHora = TempoNovexa.agora();
        return evento;
    }
    /** Emissão de crédito originada por devolução; exige cliente da venda original. */
    public static CreditoClienteEventoEntity emissaoPorDevolucao(ClienteEntity cliente, DevolucaoVendaEntity devolucao,
            VendaEntity vendaOrigem, BigDecimal valor, UsuarioEntity operador,
            UUID chaveRequisicao, String resumoRequisicao) {
        if (cliente == null) throw new IllegalArgumentException("Emissão exige cliente identificado.");
        var evento = base(cliente, TipoEventoCreditoCliente.EMISSAO, valor, operador, chaveRequisicao, resumoRequisicao);
        evento.devolucao = devolucao; evento.vendaOrigem = vendaOrigem;
        return evento;
    }
    /** Consumo do saldo como pagamento da venda destinatária; liquidação comercial, sem ingresso financeiro. */
    public static CreditoClienteEventoEntity consumo(ClienteEntity cliente, VendaEntity vendaDestino,
            CreditoClienteEventoEntity eventoOrigem, BigDecimal valor, UsuarioEntity operador,
            UUID chaveRequisicao, String resumoRequisicao) {
        if (vendaDestino == null || eventoOrigem == null)
            throw new IllegalArgumentException("Consumo exige venda destinatária e crédito de origem.");
        var evento = base(cliente, TipoEventoCreditoCliente.CONSUMO, valor, operador, chaveRequisicao, resumoRequisicao);
        evento.vendaDestino = vendaDestino; evento.eventoOrigem = eventoOrigem;
        return evento;
    }
    /** Restauração do crédito consumido, vinculada ao evento de consumo de origem; aplicada uma única vez. */
    public static CreditoClienteEventoEntity restauracao(ClienteEntity cliente, VendaEntity vendaDestino,
            CreditoClienteEventoEntity consumoOrigem, BigDecimal valor, UsuarioEntity operador,
            UUID chaveRequisicao, String resumoRequisicao) {
        if (vendaDestino == null || consumoOrigem == null || consumoOrigem.getTipo() != TipoEventoCreditoCliente.CONSUMO)
            throw new IllegalArgumentException("Restauração exige venda destinatária e consumo de origem.");
        var evento = base(cliente, TipoEventoCreditoCliente.RESTAURACAO, valor, operador, chaveRequisicao, resumoRequisicao);
        evento.vendaDestino = vendaDestino; evento.eventoOrigem = consumoOrigem;
        return evento;
    }
    public Long getId() { return id; }
    public EmpresaEntity getEmpresa() { return empresa; }
    public ClienteEntity getCliente() { return cliente; }
    public TipoEventoCreditoCliente getTipo() { return tipo; }
    public BigDecimal getValor() { return valor; }
    public DevolucaoVendaEntity getDevolucao() { return devolucao; }
    public VendaEntity getVendaOrigem() { return vendaOrigem; }
    public VendaEntity getVendaDestino() { return vendaDestino; }
    public CreditoClienteEventoEntity getEventoOrigem() { return eventoOrigem; }
    public UUID getChaveRequisicao() { return chaveRequisicao; }
    public String getResumoRequisicao() { return resumoRequisicao; }
    public LocalDateTime getDataHora() { return dataHora; }
    public UsuarioEntity getOperador() { return operador; }
}
