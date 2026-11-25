package br.com.novexa.erp.entity;

import br.com.novexa.erp.time.TempoNovexa;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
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
import java.util.UUID;

@Entity
@Table(
        name = "lojas_virtuais",
        uniqueConstraints = {
                @UniqueConstraint(name = "uk_loja_virtual_public_id", columnNames = "public_id"),
                @UniqueConstraint(name = "uk_loja_virtual_id_empresa", columnNames = {"id", "empresa_id"})
        },
        indexes = @Index(name = "idx_loja_virtual_empresa_ativo", columnList = "empresa_id,ativo")
)
public class LojaVirtualEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(optional = false, fetch = FetchType.LAZY)
    @JoinColumn(
            name = "empresa_id",
            nullable = false,
            updatable = false,
            foreignKey = @ForeignKey(name = "fk_loja_virtual_empresa")
    )
    private EmpresaEntity empresa;

    @Column(name = "public_id", nullable = false, updatable = false)
    private UUID publicId = UUID.randomUUID();

    @Enumerated(EnumType.STRING)
    @Column(name = "tipo_integracao", nullable = false, length = 30)
    private TipoIntegracaoLoja tipoIntegracao = TipoIntegracaoLoja.SITE_LOJA;

    @Column(nullable = false, length = 120)
    private String nome;

    @Column(nullable = false)
    private boolean ativo = true;

    @Column(name = "data_cadastro", nullable = false, updatable = false)
    private LocalDateTime dataCadastro;

    @Column(name = "data_atualizacao", nullable = false)
    private LocalDateTime dataAtualizacao;

    public LojaVirtualEntity() {
    }

    @PrePersist
    private void preencherDadosIniciais() {
        if (publicId == null) {
            publicId = UUID.randomUUID();
        }
        if (tipoIntegracao == null) {
            tipoIntegracao = TipoIntegracaoLoja.SITE_LOJA;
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
    public UUID getPublicId() { return publicId; }
    public TipoIntegracaoLoja getTipoIntegracao() { return tipoIntegracao; }
    public void setTipoIntegracao(TipoIntegracaoLoja tipoIntegracao) { this.tipoIntegracao = tipoIntegracao; }
    public String getNome() { return nome; }
    public void setNome(String nome) { this.nome = nome; }
    public boolean isAtivo() { return ativo; }
    public void setAtivo(boolean ativo) { this.ativo = ativo; }
    public LocalDateTime getDataCadastro() { return dataCadastro; }
    public LocalDateTime getDataAtualizacao() { return dataAtualizacao; }
}
