package br.com.novexa.erp.entity;

import br.com.novexa.erp.time.TempoNovexa;
import jakarta.persistence.*;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

@Entity
@Table(name = "devolucoes_venda", uniqueConstraints = {
        @UniqueConstraint(name = "uk_devolucao_venda_id_empresa", columnNames = {"id", "empresa_id"}),
        @UniqueConstraint(name = "uk_devolucao_venda_id_empresa_chave", columnNames = {"id", "empresa_id", "chave_requisicao"}),
        @UniqueConstraint(name = "uk_devolucao_venda_empresa_chave", columnNames = {"empresa_id", "chave_requisicao"})
}, indexes = @Index(name = "idx_devolucao_venda_empresa_data", columnList = "empresa_id,data_hora"))
public class DevolucaoVendaEntity {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY) private Long id;
    @ManyToOne(optional = false, fetch = FetchType.LAZY) @JoinColumn(name = "empresa_id", nullable = false) private EmpresaEntity empresa;
    @ManyToOne(optional = false, fetch = FetchType.LAZY) @JoinColumn(name = "venda_id", nullable = false) private VendaEntity venda;
    @ManyToOne(optional = false, fetch = FetchType.LAZY) @JoinColumn(name = "usuario_id", nullable = false) private UsuarioEntity usuario;
    @ManyToOne(optional = false, fetch = FetchType.LAZY) @JoinColumn(name = "sessao_caixa_id", nullable = false) private SessaoCaixaEntity sessaoCaixa;
    @Column(name = "chave_requisicao", nullable = false, updatable = false) private UUID chaveRequisicao;
    @Column(name = "resumo_requisicao", nullable = false, updatable = false, length = 64) private String resumoRequisicao;
    @Column(name = "data_hora", nullable = false, updatable = false) private LocalDateTime dataHora;
    @Column(nullable = false, length = 500) private String motivo;
    @Column(name = "valor_reembolso", nullable = false, precision = 19, scale = 2) private BigDecimal valorReembolso;
    @Column(name = "valor_abatimento", nullable = false, precision = 19, scale = 2) private BigDecimal valorAbatimento = BigDecimal.ZERO.setScale(2);
    @Column(name = "valor_credito", nullable = false, precision = 19, scale = 2) private BigDecimal valorCredito = BigDecimal.ZERO.setScale(2);
    @Column(name = "valor_restauracao", nullable = false, precision = 19, scale = 2) private BigDecimal valorRestauracao = BigDecimal.ZERO.setScale(2);
    @Column(name = "movimentacao_caixa_id") private Long movimentacaoCaixaId;
    @OneToMany(mappedBy = "devolucao", cascade = CascadeType.PERSIST, orphanRemoval = false)
    @OrderBy("id ASC") private List<ItemDevolucaoVendaEntity> itens = new ArrayList<>();
    @OneToMany(mappedBy = "devolucao", orphanRemoval = false)
    @OrderBy("id ASC") private List<DevolucaoComponenteFinanceiroEntity> componentes = new ArrayList<>();

    protected DevolucaoVendaEntity() { }
    public DevolucaoVendaEntity(EmpresaEntity empresa, VendaEntity venda, UsuarioEntity usuario,
            SessaoCaixaEntity sessaoCaixa, UUID chaveRequisicao, String resumoRequisicao,
            String motivo, BigDecimal valorReembolso, BigDecimal valorAbatimento, BigDecimal valorCredito,
            BigDecimal valorRestauracao) {
        this.empresa = empresa; this.venda = venda; this.usuario = usuario; this.sessaoCaixa = sessaoCaixa;
        this.chaveRequisicao = chaveRequisicao; this.resumoRequisicao = resumoRequisicao;
        this.motivo = motivo; this.valorReembolso = valorReembolso;
        this.valorAbatimento = valorAbatimento; this.valorCredito = valorCredito;
        this.valorRestauracao = valorRestauracao;
        this.dataHora = TempoNovexa.agora();
    }
    public void adicionar(ItemDevolucaoVendaEntity item) { itens.add(item); }
    public void adicionarComponente(DevolucaoComponenteFinanceiroEntity componente) { componentes.add(componente); }
    public void vincularMovimentacaoCaixa(Long id) {
        if (movimentacaoCaixaId != null || id == null) throw new IllegalStateException("Movimento de reembolso já vinculado ou inválido.");
        movimentacaoCaixaId = id;
    }
    public Long getId() { return id; }
    public EmpresaEntity getEmpresa() { return empresa; }
    public VendaEntity getVenda() { return venda; }
    public UsuarioEntity getUsuario() { return usuario; }
    public SessaoCaixaEntity getSessaoCaixa() { return sessaoCaixa; }
    public UUID getChaveRequisicao() { return chaveRequisicao; }
    public String getResumoRequisicao() { return resumoRequisicao; }
    public LocalDateTime getDataHora() { return dataHora; }
    public String getMotivo() { return motivo; }
    public BigDecimal getValorReembolso() { return valorReembolso; }
    public BigDecimal getValorAbatimento() { return valorAbatimento; }
    public BigDecimal getValorCredito() { return valorCredito; }
    public BigDecimal getValorRestauracao() { return valorRestauracao; }
    public Long getMovimentacaoCaixaId() { return movimentacaoCaixaId; }
    public List<ItemDevolucaoVendaEntity> getItens() { return List.copyOf(itens); }
    public List<DevolucaoComponenteFinanceiroEntity> getComponentes() { return List.copyOf(componentes); }
}
