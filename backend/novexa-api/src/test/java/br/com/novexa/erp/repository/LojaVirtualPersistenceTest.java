package br.com.novexa.erp.repository;

import br.com.novexa.erp.entity.EmpresaEntity;
import br.com.novexa.erp.entity.LojaVirtualEntity;
import br.com.novexa.erp.entity.PerfilUsuario;
import br.com.novexa.erp.entity.ProdutoEntity;
import br.com.novexa.erp.entity.PublicacaoProdutoLojaEntity;
import br.com.novexa.erp.entity.RegimeTributario;
import br.com.novexa.erp.entity.TipoIntegracaoLoja;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.orm.jpa.DataJpaTest;
import org.springframework.boot.test.autoconfigure.orm.jpa.TestEntityManager;
import org.springframework.orm.jpa.LocalContainerEntityManagerFactoryBean;
import org.springframework.orm.jpa.vendor.HibernateJpaVendorAdapter;

import java.math.BigDecimal;
import java.util.Map;
import java.util.UUID;
import javax.sql.DataSource;

import static org.assertj.core.api.Assertions.assertThat;

@DataJpaTest(properties = {
        "spring.datasource.url=jdbc:h2:mem:loja_virtual_persistence;MODE=PostgreSQL;DB_CLOSE_DELAY=-1",
        "spring.datasource.username=sa",
        "spring.datasource.password=",
        "spring.datasource.driver-class-name=org.h2.Driver",
        "spring.flyway.enabled=false",
        "spring.jpa.hibernate.ddl-auto=create-drop"
})
class LojaVirtualPersistenceTest {

    @Autowired
    private LojaVirtualRepository lojaRepository;

    @Autowired
    private PublicacaoProdutoLojaRepository publicacaoRepository;

    @Autowired
    private EmpresaRepository empresaRepository;

    @Autowired
    private ProdutoRepository produtoRepository;

    @Autowired
    private TestEntityManager entityManager;

    @Autowired
    private DataSource dataSource;

    @Test
    void persisteLojasPorEmpresaEPublicacaoSemDuplicarProduto() {
        EmpresaEntity empresa = criarEmpresa("11222333000190");
        EmpresaEntity outraEmpresa = criarEmpresa("11222333000191");
        LojaVirtualEntity loja = criarLoja(empresa, "Loja A");
        LojaVirtualEntity outraLoja = criarLoja(empresa, "Loja B");
        ProdutoEntity produto = criarProduto(empresa, "PROD-LOJA-1");

        var publicacao = new PublicacaoProdutoLojaEntity();
        publicacao.setEmpresa(empresa);
        publicacao.setLoja(loja);
        publicacao.setProduto(produto);
        var salva = publicacaoRepository.saveAndFlush(publicacao);

        entityManager.clear();

        var lojaPersistida = lojaRepository.findByPublicId(loja.getPublicId()).orElseThrow();
        var publicacaoPersistida = publicacaoRepository.findByEmpresa_IdAndLoja_IdAndProduto_Id(
                empresa.getId(),
                loja.getId(),
                produto.getId()
        ).orElseThrow();

        assertThat(lojaPersistida.getEmpresa().getId()).isEqualTo(empresa.getId());
        assertThat(lojaPersistida.getPublicId()).isEqualTo(loja.getPublicId());
        assertThat(lojaPersistida.getPublicId().version()).isEqualTo(4);
        assertThat(outraLoja.getEmpresa().getId()).isEqualTo(empresa.getId());
        assertThat(outraLoja.getPublicId()).isNotEqualTo(loja.getPublicId());
        assertThat(lojaPersistida.getTipoIntegracao()).isEqualTo(TipoIntegracaoLoja.SITE_LOJA);
        assertThat(publicacaoPersistida.getId()).isEqualTo(salva.getId());
        assertThat(publicacaoPersistida.isPublicado()).isFalse();
        UUID productRef = UUID.fromString(publicacaoPersistida.getProductRef());
        assertThat(productRef.version()).isEqualTo(4);
        publicacaoPersistida.setPublicado(true);
        publicacaoRepository.saveAndFlush(publicacaoPersistida);
        publicacaoPersistida.setPublicado(false);
        publicacaoRepository.saveAndFlush(publicacaoPersistida);
        assertThat(publicacaoPersistida.getProductRef()).isEqualTo(productRef.toString());
        publicacaoPersistida.registrarExposicaoProductRef();
        publicacaoRepository.saveAndFlush(publicacaoPersistida);
        assertThat(org.assertj.core.api.Assertions.catchThrowable(
                () -> publicacaoPersistida.atribuirProductRefLegadoConfirmado(UUID.randomUUID().toString(), true)))
                .isInstanceOf(IllegalStateException.class);
        assertThat(org.assertj.core.api.Assertions.catchThrowable(
                () -> publicacaoPersistida.atribuirProductRefLegadoConfirmado(UUID.randomUUID().toString(), false)))
                .isInstanceOf(IllegalArgumentException.class);
        assertThat(publicacaoRepository.findAllByEmpresa_IdAndLoja_IdOrderByProduto_IdAsc(
                empresa.getId(), loja.getId()
        )).hasSize(1);
        assertThat(lojaRepository.findAllByEmpresaIdOrderByNomeAscIdAsc(outraEmpresa.getId())).isEmpty();
        assertThat(produtoRepository.findById(produto.getId())).get()
                .extracting(ProdutoEntity::getEstoqueAtual)
                .isEqualTo(new BigDecimal("25.000"));
    }

    @Test
    void productRefEUnicoPorLojaEIndependenteEntreLojas() {
        EmpresaEntity empresa = criarEmpresa("11222333000192");
        LojaVirtualEntity lojaA = criarLoja(empresa, "Loja A");
        LojaVirtualEntity lojaB = criarLoja(empresa, "Loja B");
        ProdutoEntity produtoA = criarProduto(empresa, "PROD-REF-A");
        ProdutoEntity produtoB = criarProduto(empresa, "PROD-REF-B");

        var primeira = vinculo(empresa, lojaA, produtoA, "mustache-item-1");
        publicacaoRepository.saveAndFlush(primeira);
        publicacaoRepository.saveAndFlush(vinculo(empresa, lojaB, produtoB, "mustache-item-1"));

        assertThat(org.assertj.core.api.Assertions.catchThrowable(() -> publicacaoRepository.saveAndFlush(
                vinculo(empresa, lojaA, produtoB, "mustache-item-1"))))
                .isInstanceOf(RuntimeException.class);
    }

    private PublicacaoProdutoLojaEntity vinculo(EmpresaEntity empresa, LojaVirtualEntity loja,
            ProdutoEntity produto, String productRef) {
        var vinculo = new PublicacaoProdutoLojaEntity();
        vinculo.setEmpresa(empresa);
        vinculo.setLoja(loja);
        vinculo.setProduto(produto);
        vinculo.atribuirProductRefLegadoConfirmado(productRef, true);
        return vinculo;
    }

    @Test
    void hibernateValidaMapeamentosNoBancoDescartavel() {
        var factory = new LocalContainerEntityManagerFactoryBean();
        factory.setDataSource(dataSource);
        factory.setPackagesToScan("br.com.novexa.erp.entity");
        factory.setJpaVendorAdapter(new HibernateJpaVendorAdapter());
        factory.setJpaPropertyMap(Map.of(
                "hibernate.hbm2ddl.auto", "validate",
                "hibernate.physical_naming_strategy",
                "org.hibernate.boot.model.naming.CamelCaseToUnderscoresNamingStrategy"
        ));

        try {
            factory.afterPropertiesSet();
        } finally {
            factory.destroy();
        }
    }

    private EmpresaEntity criarEmpresa(String cnpj) {
        var empresa = new EmpresaEntity();
        empresa.setRazaoSocial("Empresa Loja Virtual");
        empresa.setNomeFantasia("Empresa Loja Virtual");
        empresa.setCnpj(cnpj);
        empresa.setAtivo(true);
        empresa.getCadastro().setRegimeTributario(RegimeTributario.SIMPLES_NACIONAL);
        empresa.getCadastro().setLatitude(new BigDecimal("-23.5505200"));
        empresa.getCadastro().setLongitude(new BigDecimal("-46.6333080"));
        return empresaRepository.saveAndFlush(empresa);
    }

    private LojaVirtualEntity criarLoja(EmpresaEntity empresa, String nome) {
        var loja = new LojaVirtualEntity();
        loja.setEmpresa(empresa);
        loja.setNome(nome);
        return lojaRepository.saveAndFlush(loja);
    }

    private ProdutoEntity criarProduto(EmpresaEntity empresa, String codigo) {
        var produto = new ProdutoEntity();
        produto.setEmpresa(empresa);
        produto.setCodigoInterno(codigo);
        produto.setNome("Produto da Loja");
        produto.setUnidadeMedida("UN");
        produto.setPrecoCusto(new BigDecimal("8.00"));
        produto.setPrecoVenda(new BigDecimal("12.00"));
        produto.setEstoqueAtual(new BigDecimal("25.000"));
        produto.setEstoqueMinimo(BigDecimal.ZERO);
        produto.setControlaEstoque(true);
        produto.setAtivo(true);
        return produtoRepository.saveAndFlush(produto);
    }
}
