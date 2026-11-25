package br.com.novexa.erp.entity;

import jakarta.persistence.*;
import java.math.BigDecimal;

@Entity
@Table(name = "itens_devolucao_venda", uniqueConstraints = @UniqueConstraint(
        name = "uk_item_devolucao_origem", columnNames = {"devolucao_id", "empresa_id", "item_venda_id"}),
        indexes = @Index(name = "idx_item_devolucao_origem", columnList = "empresa_id,item_venda_id"))
public class ItemDevolucaoVendaEntity {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY) private Long id;
    @ManyToOne(optional = false, fetch = FetchType.LAZY) @JoinColumns({
            @JoinColumn(name = "devolucao_id", referencedColumnName = "id", nullable = false),
            @JoinColumn(name = "empresa_id", referencedColumnName = "empresa_id", nullable = false),
            @JoinColumn(name = "chave_requisicao", referencedColumnName = "chave_requisicao", nullable = false)})
    private DevolucaoVendaEntity devolucao;
    @ManyToOne(optional = false, fetch = FetchType.LAZY) @JoinColumns({
            @JoinColumn(name = "venda_id", referencedColumnName = "venda_id", nullable = false),
            @JoinColumn(name = "item_venda_id", referencedColumnName = "id", nullable = false)})
    private ItemVendaEntity itemVenda;
    @Enumerated(EnumType.STRING) @Column(nullable = false, length = 24) private CondicaoItemDevolucao condicao;
    @Column(nullable = false, precision = 19, scale = 3) private BigDecimal quantidade;
    @Column(name = "valor_elegivel", nullable = false, precision = 19, scale = 2) private BigDecimal valorElegivel;
    @Column(name = "movimentacao_estoque_id") private Long movimentacaoEstoqueId;

    protected ItemDevolucaoVendaEntity() { }
    public ItemDevolucaoVendaEntity(DevolucaoVendaEntity devolucao, ItemVendaEntity itemVenda,
            CondicaoItemDevolucao condicao, BigDecimal quantidade, BigDecimal valorElegivel) {
        this.devolucao = devolucao; this.itemVenda = itemVenda; this.condicao = condicao;
        this.quantidade = quantidade; this.valorElegivel = valorElegivel;
    }
    public void vincularMovimentacaoEstoque(Long id) { this.movimentacaoEstoqueId = id; }
    public Long getId() { return id; }
    public DevolucaoVendaEntity getDevolucao() { return devolucao; }
    public ItemVendaEntity getItemVenda() { return itemVenda; }
    public CondicaoItemDevolucao getCondicao() { return condicao; }
    public BigDecimal getQuantidade() { return quantidade; }
    public BigDecimal getValorElegivel() { return valorElegivel; }
    public Long getMovimentacaoEstoqueId() { return movimentacaoEstoqueId; }
}
