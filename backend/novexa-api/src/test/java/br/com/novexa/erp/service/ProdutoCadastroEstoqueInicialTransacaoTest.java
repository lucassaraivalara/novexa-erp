package br.com.novexa.erp.service;

import br.com.novexa.erp.dto.ProdutoRequestDTO;
import br.com.novexa.erp.entity.EmpresaEntity;
import br.com.novexa.erp.entity.OrigemMovimentacaoEstoque;
import br.com.novexa.erp.entity.ProdutoEntity;
import br.com.novexa.erp.entity.TipoMovimentacaoEstoque;
import br.com.novexa.erp.repository.EmpresaRepository;
import br.com.novexa.erp.repository.ProdutoRepository;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.bean.override.mockito.MockitoBean;

import java.math.BigDecimal;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doThrow;

@SpringBootTest(properties = {
        "novexa.jwt.secret=synthetic-evo003-test-key-with-more-than-32-bytes",
        "novexa.jwt.expiration-ms=3600000"
})
class ProdutoCadastroEstoqueInicialTransacaoTest {
    @Autowired private ProdutoService produtoService;
    @Autowired private EmpresaRepository empresas;
    @Autowired private ProdutoRepository produtos;
    @MockitoBean private MovimentacaoEstoqueService movimentacaoEstoque;

    private Long empresaId;

    @AfterEach
    void limparEmpresaSintetica() {
        if (empresaId != null) empresas.deleteById(empresaId);
    }

    @Test
    void falhaAoGravarMovimentoReverteProdutoNovoNaMesmaTransacao() {
        var empresa = new EmpresaEntity();
        empresa.setRazaoSocial("EVO003 transacao sintetica");
        empresa.setNomeFantasia("EVO003 teste transacao");
        empresa.setCnpj("9" + System.currentTimeMillis());
        empresa.setAtivo(true);
        empresaId = empresas.saveAndFlush(empresa).getId();

        String codigo = "EVO003-ROLLBACK-" + empresaId;
        var produto = new ProdutoEntity();
        produto.setCodigoInterno(codigo);
        produto.setNome("Produto sintetico para rollback");
        produto.setUnidadeMedida("KG");
        produto.setPrecoCusto(BigDecimal.ZERO);
        produto.setPrecoVenda(BigDecimal.ONE);
        produto.setControlaEstoque(true);
        produto.setAtivo(true);
        var pedido = new ProdutoRequestDTO();
        pedido.setEstoqueInicial(new BigDecimal("1.250"));

        doThrow(new IllegalStateException("falha sintetica no movimento"))
                .when(movimentacaoEstoque).movimentar(eq(empresaId), anyLong(), eq(3L),
                        eq(TipoMovimentacaoEstoque.ENTRADA), eq(OrigemMovimentacaoEstoque.MANUAL),
                        eq(new BigDecimal("1.250")), anyString());

        assertThatThrownBy(() -> produtoService.salvar(produto, empresaId, null, pedido, 3L))
                .isInstanceOf(IllegalStateException.class)
                .hasMessage("falha sintetica no movimento");

        assertThat(produtos.existsByEmpresaIdAndCodigoInterno(empresaId, codigo)).isFalse();
    }
}
