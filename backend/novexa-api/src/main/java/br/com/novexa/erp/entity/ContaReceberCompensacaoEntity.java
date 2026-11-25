package br.com.novexa.erp.entity;

import br.com.novexa.erp.time.TempoNovexa;
import jakarta.persistence.*;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.UUID;

@Entity
@Table(name = "conta_receber_compensacoes", uniqueConstraints = {
        @UniqueConstraint(name = "uk_cr_comp_id_empresa", columnNames = {"id", "empresa_id"}),
        @UniqueConstraint(name = "uk_cr_comp_chave", columnNames = {"empresa_id", "chave_requisicao"})
}, indexes = @Index(name = "idx_cr_comp_conta", columnList = "empresa_id,conta_receber_id"))
public class ContaReceberCompensacaoEntity {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY) private Long id;
    @ManyToOne(optional = false, fetch = FetchType.LAZY)
    @JoinColumn(name = "empresa_id", nullable = false, updatable = false) private EmpresaEntity empresa;
    @ManyToOne(optional = false, fetch = FetchType.LAZY)
    @JoinColumn(name = "conta_receber_id", nullable = false, updatable = false) private ContaReceberEntity contaReceber;
    @ManyToOne(optional = false, fetch = FetchType.LAZY)
    @JoinColumn(name = "componente_id", nullable = false, updatable = false)
    private DevolucaoComponenteFinanceiroEntity componente;
    @ManyToOne(optional = false, fetch = FetchType.LAZY)
    @JoinColumn(name = "devolucao_id", nullable = false, updatable = false) private DevolucaoVendaEntity devolucao;
    @Column(nullable = false, precision = 19, scale = 2) private BigDecimal valor;
    @Column(name = "data_hora", nullable = false, updatable = false) private LocalDateTime dataHora;
    @ManyToOne(optional = false, fetch = FetchType.LAZY)
    @JoinColumn(name = "operador_id", nullable = false, updatable = false) private UsuarioEntity operador;
    @Column(name = "chave_requisicao", nullable = false, updatable = false) private UUID chaveRequisicao;
    @Column(name = "resumo_requisicao", nullable = false, updatable = false, length = 64) private String resumoRequisicao;

    protected ContaReceberCompensacaoEntity() { }
    public ContaReceberCompensacaoEntity(ContaReceberEntity contaReceber,
            DevolucaoComponenteFinanceiroEntity componente, DevolucaoVendaEntity devolucao,
            BigDecimal valor, UsuarioEntity operador, UUID chaveRequisicao, String resumoRequisicao) {
        this.empresa = contaReceber.getEmpresa();
        this.contaReceber = contaReceber; this.componente = componente; this.devolucao = devolucao;
        this.valor = valor; this.operador = operador;
        this.chaveRequisicao = chaveRequisicao; this.resumoRequisicao = resumoRequisicao;
        this.dataHora = TempoNovexa.agora();
    }
    public Long getId() { return id; }
    public EmpresaEntity getEmpresa() { return empresa; }
    public ContaReceberEntity getContaReceber() { return contaReceber; }
    public DevolucaoComponenteFinanceiroEntity getComponente() { return componente; }
    public DevolucaoVendaEntity getDevolucao() { return devolucao; }
    public BigDecimal getValor() { return valor; }
    public LocalDateTime getDataHora() { return dataHora; }
    public UsuarioEntity getOperador() { return operador; }
    public UUID getChaveRequisicao() { return chaveRequisicao; }
    public String getResumoRequisicao() { return resumoRequisicao; }
}
