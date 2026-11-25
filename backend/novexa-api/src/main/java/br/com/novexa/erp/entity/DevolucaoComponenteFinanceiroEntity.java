package br.com.novexa.erp.entity;

import br.com.novexa.erp.time.TempoNovexa;
import jakarta.persistence.*;
import java.math.BigDecimal;
import java.time.LocalDateTime;

@Entity
@Table(name = "devolucao_componentes_financeiros", uniqueConstraints = {
        @UniqueConstraint(name = "uk_dev_comp_id_empresa", columnNames = {"id", "empresa_id"}),
        @UniqueConstraint(name = "uk_dev_comp_devolucao_tipo", columnNames = {"devolucao_id", "empresa_id", "tipo"})
}, indexes = @Index(name = "idx_dev_comp_devolucao", columnList = "empresa_id,devolucao_id"))
public class DevolucaoComponenteFinanceiroEntity {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY) private Long id;
    @ManyToOne(optional = false, fetch = FetchType.LAZY)
    @JoinColumn(name = "empresa_id", nullable = false, updatable = false) private EmpresaEntity empresa;
    @ManyToOne(optional = false, fetch = FetchType.LAZY)
    @JoinColumn(name = "devolucao_id", nullable = false, updatable = false) private DevolucaoVendaEntity devolucao;
    @Column(name = "chave_requisicao", nullable = false, updatable = false) private java.util.UUID chaveRequisicao;
    @Enumerated(EnumType.STRING) @Column(nullable = false, length = 24)
    private TipoComponenteFinanceiroDevolucao tipo;
    @Column(nullable = false, precision = 19, scale = 2) private BigDecimal valor;
    @Enumerated(EnumType.STRING) @Column(name = "meio_reembolso", length = 20)
    private MeioReembolsoDevolucao meioReembolso;
    @OneToOne(mappedBy = "componente", fetch = FetchType.LAZY, cascade = CascadeType.PERSIST)
    private ReembolsoExternoDevolucaoEntity reembolsoExterno;
    @Column(name = "evento_credito_id") private Long eventoCreditoId;
    @Column(name = "data_hora", nullable = false, updatable = false) private LocalDateTime dataHora;

    protected DevolucaoComponenteFinanceiroEntity() { }
    public DevolucaoComponenteFinanceiroEntity(DevolucaoVendaEntity devolucao,
            TipoComponenteFinanceiroDevolucao tipo, BigDecimal valor, MeioReembolsoDevolucao meioReembolso) {
        this.empresa = devolucao.getEmpresa();
        this.devolucao = devolucao; this.chaveRequisicao = devolucao.getChaveRequisicao();
        this.tipo = tipo; this.valor = valor; this.meioReembolso = meioReembolso;
        this.dataHora = TempoNovexa.agora();
        if (tipo == TipoComponenteFinanceiroDevolucao.REEMBOLSO && meioReembolso == null)
            throw new IllegalArgumentException("Meio de reembolso obrigatório.");
        if (tipo != TipoComponenteFinanceiroDevolucao.REEMBOLSO && meioReembolso != null)
            throw new IllegalArgumentException("Meio de reembolso apenas para componente de reembolso.");
    }
    public void vincularEventoCredito(Long id) {
        if (tipo != TipoComponenteFinanceiroDevolucao.CREDITO || eventoCreditoId != null || id == null)
            throw new IllegalStateException("Evento de crédito incompatível com o componente.");
        eventoCreditoId = id;
    }
    public void vincularReembolsoExterno(ReembolsoExternoDevolucaoEntity reembolsoExterno) {
        if (tipo != TipoComponenteFinanceiroDevolucao.REEMBOLSO || this.reembolsoExterno != null || reembolsoExterno == null)
            throw new IllegalStateException("Reembolso externo incompatível com o componente.");
        this.reembolsoExterno = reembolsoExterno;
    }
    public Long getId() { return id; }
    public EmpresaEntity getEmpresa() { return empresa; }
    public DevolucaoVendaEntity getDevolucao() { return devolucao; }
    public TipoComponenteFinanceiroDevolucao getTipo() { return tipo; }
    public BigDecimal getValor() { return valor; }
    public MeioReembolsoDevolucao getMeioReembolso() { return meioReembolso; }
    public ReembolsoExternoDevolucaoEntity getReembolsoExterno() { return reembolsoExterno; }
    public Long getEventoCreditoId() { return eventoCreditoId; }
    public LocalDateTime getDataHora() { return dataHora; }
}
