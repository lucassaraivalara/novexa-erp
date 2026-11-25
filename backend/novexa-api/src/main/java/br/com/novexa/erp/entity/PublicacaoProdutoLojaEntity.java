package br.com.novexa.erp.entity;

import br.com.novexa.erp.time.TempoNovexa;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.ForeignKey;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Index;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.PrePersist;
import jakarta.persistence.PreUpdate;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;

import java.time.LocalDateTime;
import java.util.Objects;
import java.util.UUID;

@Entity
@Table(
        name = "publicacao_produto_loja",
        uniqueConstraints = {
                @UniqueConstraint(
                        name = "uk_publicacao_produto_loja_par",
                        columnNames = {"loja_id", "produto_id"}
                ),
                @UniqueConstraint(
                        name = "uk_publicacao_produto_loja_product_ref",
                        columnNames = {"loja_id", "product_ref"}
                )
        },
        indexes = {
                @Index(
                        name = "idx_publicacao_produto_loja_empresa_loja_publicado",
                        columnList = "empresa_id,loja_id,publicado"
                ),
                @Index(
                        name = "idx_publicacao_produto_loja_empresa_produto",
                        columnList = "empresa_id,produto_id"
                )
        }
)
public class PublicacaoProdutoLojaEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(optional = false, fetch = FetchType.LAZY)
    @JoinColumn(
            name = "empresa_id",
            nullable = false,
            updatable = false,
            foreignKey = @ForeignKey(name = "fk_publicacao_produto_loja_empresa")
    )
    private EmpresaEntity empresa;

    @ManyToOne(optional = false, fetch = FetchType.LAZY)
    @JoinColumn(
            name = "loja_id",
            nullable = false,
            updatable = false,
            foreignKey = @ForeignKey(name = "fk_publicacao_produto_loja_loja")
    )
    private LojaVirtualEntity loja;

    @ManyToOne(optional = false, fetch = FetchType.LAZY)
    @JoinColumn(
            name = "produto_id",
            nullable = false,
            updatable = false,
            foreignKey = @ForeignKey(name = "fk_publicacao_produto_loja_produto")
    )
    private ProdutoEntity produto;

    @Column(name = "product_ref", nullable = false, length = 120)
    private String productRef;

    @Column(name = "product_ref_exposto_em")
    private LocalDateTime productRefExpostoEm;

    @Column(nullable = false)
    private boolean publicado;

    @Column(name = "data_cadastro", nullable = false, updatable = false)
    private LocalDateTime dataCadastro;

    @Column(name = "data_atualizacao", nullable = false)
    private LocalDateTime dataAtualizacao;

    public PublicacaoProdutoLojaEntity() {
    }

    @PrePersist
    private void preencherDadosIniciais() {
        if (productRef == null || productRef.isBlank()) {
            productRef = UUID.randomUUID().toString();
        }
        if (dataCadastro == null) {
            dataCadastro = TempoNovexa.agora();
        }
        if (dataAtualizacao == null) {
            dataAtualizacao = dataCadastro;
        }
    }

    @PreUpdate
    private void atualizarData() {
        dataAtualizacao = TempoNovexa.agora();
    }

    public Long getId() { return id; }
    public EmpresaEntity getEmpresa() { return empresa; }
    public void setEmpresa(EmpresaEntity empresa) { this.empresa = empresa; }
    public LojaVirtualEntity getLoja() { return loja; }
    public void setLoja(LojaVirtualEntity loja) { this.loja = loja; }
    public ProdutoEntity getProduto() { return produto; }
    public void setProduto(ProdutoEntity produto) { this.produto = produto; }
    public String getProductRef() { return productRef; }
    public void atribuirProductRefLegadoConfirmado(String productRef, boolean correspondenciaConfirmada) {
        if (!correspondenciaConfirmada) {
            throw new IllegalArgumentException("A correspondência do identificador legado precisa estar confirmada.");
        }
        if (productRefExpostoEm != null && !Objects.equals(this.productRef, productRef)) {
            throw new IllegalStateException("productRef não pode ser alterado após exposição pública.");
        }
        if (productRef == null || productRef.isBlank() || productRef.length() > 120)
            throw new IllegalArgumentException("productRef deve ter entre 1 e 120 caracteres.");
        this.productRef = productRef;
    }
    public LocalDateTime getProductRefExpostoEm() { return productRefExpostoEm; }
    public void registrarExposicaoProductRef() {
        if (productRefExpostoEm == null) productRefExpostoEm = TempoNovexa.agora();
    }
    public boolean isPublicado() { return publicado; }
    public void setPublicado(boolean publicado) { this.publicado = publicado; }
    public LocalDateTime getDataCadastro() { return dataCadastro; }
    public LocalDateTime getDataAtualizacao() { return dataAtualizacao; }
}
