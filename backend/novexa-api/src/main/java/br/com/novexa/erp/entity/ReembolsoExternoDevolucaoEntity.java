package br.com.novexa.erp.entity;

import br.com.novexa.erp.time.TempoNovexa;
import jakarta.persistence.*;
import java.math.BigDecimal;
import java.time.LocalDateTime;

@Entity
@Table(name = "reembolsos_externos_devolucao", uniqueConstraints =
        @UniqueConstraint(name = "uk_reemb_ext_id_empresa", columnNames = {"id", "empresa_id"}),
        indexes = @Index(name = "idx_reemb_ext_pendentes", columnList = "empresa_id,status,id"))
public class ReembolsoExternoDevolucaoEntity {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY) private Long id;
    @ManyToOne(optional = false, fetch = FetchType.LAZY)
    @JoinColumn(name = "empresa_id", nullable = false, updatable = false) private EmpresaEntity empresa;
    @ManyToOne(optional = false, fetch = FetchType.LAZY)
    @JoinColumn(name = "componente_id", nullable = false, updatable = false)
    private DevolucaoComponenteFinanceiroEntity componente;
    @Enumerated(EnumType.STRING) @Column(nullable = false, length = 20) private MeioReembolsoDevolucao meio;
    @Column(nullable = false, precision = 19, scale = 2) private BigDecimal valor;
    @Enumerated(EnumType.STRING) @Column(nullable = false, length = 20) private StatusReembolsoExterno status = StatusReembolsoExterno.PENDENTE;
    @Column(name = "solicitado_em", nullable = false, updatable = false) private LocalDateTime solicitadoEm;
    @ManyToOne(optional = false, fetch = FetchType.LAZY)
    @JoinColumn(name = "operador_solicitacao_id", nullable = false, updatable = false) private UsuarioEntity operadorSolicitacao;
    @Column(name = "confirmado_em") private LocalDateTime confirmadoEm;
    @ManyToOne(fetch = FetchType.LAZY) @JoinColumn(name = "operador_confirmacao_id") private UsuarioEntity operadorConfirmacao;
    @Column(length = 500) private String evidencia;

    protected ReembolsoExternoDevolucaoEntity() { }
    public ReembolsoExternoDevolucaoEntity(DevolucaoComponenteFinanceiroEntity componente,
            UsuarioEntity operadorSolicitacao) {
        if (componente.getMeioReembolso() == null || componente.getMeioReembolso() == MeioReembolsoDevolucao.DINHEIRO)
            throw new IllegalArgumentException("Reembolso externo exige meio não presencial.");
        this.empresa = componente.getDevolucao().getEmpresa();
        this.componente = componente; this.meio = componente.getMeioReembolso();
        this.valor = componente.getValor(); this.operadorSolicitacao = operadorSolicitacao;
        this.solicitadoEm = TempoNovexa.agora();
    }
    /** Confirmação efetiva com evidência; idempotente e aplicada uma única vez. */
    public void confirmar(UsuarioEntity operador, String evidencia) {
        if (status == StatusReembolsoExterno.CONFIRMADO) return;
        if (status == StatusReembolsoExterno.REJEITADO)
            throw new IllegalStateException("Reembolso rejeitado não pode ser confirmado.");
        if (evidencia == null || evidencia.isBlank())
            throw new IllegalStateException("Confirmação exige evidência da operação efetiva.");
        this.evidencia = evidencia.strip().length() <= 500 ? evidencia.strip() : evidencia.strip().substring(0, 500);
        this.status = StatusReembolsoExterno.CONFIRMADO;
        this.confirmadoEm = TempoNovexa.agora();
        this.operadorConfirmacao = operador;
    }
    public Long getId() { return id; }
    public EmpresaEntity getEmpresa() { return empresa; }
    public DevolucaoComponenteFinanceiroEntity getComponente() { return componente; }
    public MeioReembolsoDevolucao getMeio() { return meio; }
    public BigDecimal getValor() { return valor; }
    public StatusReembolsoExterno getStatus() { return status; }
    public LocalDateTime getSolicitadoEm() { return solicitadoEm; }
    public UsuarioEntity getOperadorSolicitacao() { return operadorSolicitacao; }
    public LocalDateTime getConfirmadoEm() { return confirmadoEm; }
    public UsuarioEntity getOperadorConfirmacao() { return operadorConfirmacao; }
    public String getEvidencia() { return evidencia; }
}
