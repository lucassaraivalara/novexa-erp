package br.com.novexa.erp.service;

import br.com.novexa.erp.entity.EmpresaEntity;
import br.com.novexa.erp.entity.ProdutoEntity;
import br.com.novexa.erp.exception.ProdutoCodigoDuplicadoException;
import br.com.novexa.erp.exception.ProdutoInvalidoException;
import br.com.novexa.erp.exception.ProdutoNotFoundException;
import br.com.novexa.erp.repository.ProdutoRepository;
import br.com.novexa.erp.support.ImagemWebpTeste;
import br.com.novexa.erp.storage.ArquivoStorageService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class ProdutoServiceTest {

    @Mock
    private ProdutoRepository produtoRepository;

    @Mock
    private EmpresaService empresaService;
    @Mock private br.com.novexa.erp.repository.FornecedorRepository fornecedorRepository;

        @Mock
        private ArquivoStorageService arquivoStorageService;

    @Mock private br.com.novexa.erp.repository.UsuarioRepository usuarios;
    @Mock private br.com.novexa.erp.repository.ProdutoImagemRepository produtoImagens;
    @Mock private ProdutoImagemLimpezaService limpezaImagens;
    @Mock private CatalogoPublicoLojaService catalogoPublicoLojaService;
    @Mock private MovimentacaoEstoqueService movimentacaoEstoque;
    @Mock private ComposicaoProdutoService composicoes;
    private ProdutoService produtoService;

    @BeforeEach
    void configurar() {
                produtoService = new ProdutoService(produtoRepository, empresaService, arquivoStorageService, fornecedorRepository, org.mockito.Mockito.mock(br.com.novexa.erp.repository.CategoriaProdutoRepository.class), org.mockito.Mockito.mock(br.com.novexa.erp.repository.SubcategoriaProdutoRepository.class), org.mockito.Mockito.mock(br.com.novexa.erp.repository.MarcaRepository.class), org.mockito.Mockito.mock(br.com.novexa.erp.repository.ProdutoFornecedorRepository.class), usuarios, org.mockito.Mockito.mock(br.com.novexa.erp.repository.ProdutoAuditoriaRepository.class), produtoImagens, limpezaImagens, movimentacaoEstoque);
        org.springframework.test.util.ReflectionTestUtils.setField(produtoService,
                "catalogoPublicoLojaService", catalogoPublicoLojaService);
        org.springframework.test.util.ReflectionTestUtils.setField(produtoService, "composicoes", composicoes);
    }

    @Test
    void deveSalvarProdutoComEmpresaEValoresBigDecimal() {
        EmpresaEntity empresa = criarEmpresa(2L);
        ProdutoEntity produto = criarProduto();
        produto.setUnidadeMedida(" un. ");

        when(empresaService.buscarPorId(2L)).thenReturn(empresa);
        when(produtoRepository.existsByEmpresaIdAndCodigoInterno(2L, "SKU-001"))
                .thenReturn(false);
        when(produtoRepository.existsByEmpresaIdAndCodigoBarras(2L, "7891234567890"))
                .thenReturn(false);
        when(produtoRepository.save(any(ProdutoEntity.class)))
                .thenAnswer(invocacao -> invocacao.getArgument(0));

        ProdutoEntity produtoSalvo = produtoService.salvar(produto, 2L);

        assertThat(produtoSalvo.getEmpresa()).isSameAs(empresa);
        assertThat(produtoSalvo.getUnidadeMedida()).isEqualTo("UN");
        assertThat(produtoSalvo.getPrecoVenda()).isEqualByComparingTo("19.90");
        assertThat(produtoSalvo.getEstoqueAtual()).isEqualByComparingTo("0.000");
    }

    @Test
    void deveRegistrarUmaEntradaInicialComUsuarioEPrecisaoFracionada() {
        EmpresaEntity empresa = criarEmpresa(2L);
        ProdutoEntity produto = criarProduto();
        var pedido = new br.com.novexa.erp.dto.ProdutoRequestDTO();
        pedido.setEstoqueInicial(new BigDecimal("2.375"));
        when(empresaService.buscarPorId(2L)).thenReturn(empresa);
        when(produtoRepository.existsByEmpresaIdAndCodigoInterno(2L, "SKU-001")).thenReturn(false);
        when(produtoRepository.existsByEmpresaIdAndCodigoBarras(2L, "7891234567890")).thenReturn(false);
        when(produtoRepository.save(any(ProdutoEntity.class))).thenAnswer(invocacao -> {
            ProdutoEntity salvo = invocacao.getArgument(0);
            salvo.setId(42L);
            return salvo;
        });

        produtoService.salvar(produto, 2L, null, pedido, 3L);

        verify(movimentacaoEstoque, org.mockito.Mockito.times(1)).movimentar(
                eq(2L), eq(42L), eq(3L), eq(br.com.novexa.erp.entity.TipoMovimentacaoEstoque.ENTRADA),
                eq(br.com.novexa.erp.entity.OrigemMovimentacaoEstoque.MANUAL),
                eq(new BigDecimal("2.375")), eq("Estoque inicial no cadastro do produto"));
    }

    @Test
    void naoRegistraEstoqueInicialSeControleDaEmpresaEstiverDesativado() {
        EmpresaEntity empresa = criarEmpresa(2L);
        empresa.setControlaEstoque(false);
        var pedido = new br.com.novexa.erp.dto.ProdutoRequestDTO();
        pedido.setEstoqueInicial(BigDecimal.ONE);
        when(empresaService.buscarPorId(2L)).thenReturn(empresa);

        assertThatThrownBy(() -> produtoService.salvar(criarProduto(), 2L, null, pedido, 3L))
                .isInstanceOf(ProdutoInvalidoException.class)
                .hasMessage("O controle de estoque está desativado para esta empresa.");
        verify(produtoRepository, never()).save(any(ProdutoEntity.class));
        verify(movimentacaoEstoque, never()).movimentar(any(), any(), any(), any(), any(), any(), any());
    }

    @Test
    void naoRegistraEstoqueInicialParaProdutoSemControleDeEstoque() {
        EmpresaEntity empresa = criarEmpresa(2L);
        ProdutoEntity produto = criarProduto();
        produto.setControlaEstoque(false);
        var pedido = new br.com.novexa.erp.dto.ProdutoRequestDTO();
        pedido.setEstoqueInicial(BigDecimal.ONE);
        when(empresaService.buscarPorId(2L)).thenReturn(empresa);

        assertThatThrownBy(() -> produtoService.salvar(produto, 2L, null, pedido, 3L))
                .isInstanceOf(ProdutoInvalidoException.class)
                .hasMessage("Produto sem controle de estoque não recebe estoque inicial.");
        verify(produtoRepository, never()).save(any(ProdutoEntity.class));
        verify(movimentacaoEstoque, never()).movimentar(any(), any(), any(), any(), any(), any(), any());
    }

    @Test
    void naoRegistraEstoqueInicialParaKitOuCombo() {
        EmpresaEntity empresa = criarEmpresa(2L);
        ProdutoEntity produto = criarProduto();
        produto.setComposto(true);
        var pedido = new br.com.novexa.erp.dto.ProdutoRequestDTO();
        pedido.setEstoqueInicial(BigDecimal.ONE);
        when(empresaService.buscarPorId(2L)).thenReturn(empresa);

        assertThatThrownBy(() -> produtoService.salvar(produto, 2L, null, pedido, 3L))
                .isInstanceOf(ProdutoInvalidoException.class)
                .hasMessage("Kit/Combo não recebe estoque físico. Movimente os componentes.");
        verify(produtoRepository, never()).save(any(ProdutoEntity.class));
        verify(movimentacaoEstoque, never()).movimentar(any(), any(), any(), any(), any(), any(), any());
    }

    @ParameterizedTest
    @CsvSource({"UN, UN", "CX, CX"})
    void devePreservarUnidadesCanonicasAoSalvar(String entrada, String esperada) {
        ProdutoEntity produtoSalvo = salvarProdutoComUnidade(entrada);

        assertThat(produtoSalvo.getUnidadeMedida()).isEqualTo(esperada);
    }

    @Test
    void deveRecusarCodigoInternoDuplicadoNaMesmaEmpresa() {
        EmpresaEntity empresa = criarEmpresa(2L);
        ProdutoEntity produto = criarProduto();

        when(empresaService.buscarPorId(2L)).thenReturn(empresa);
        when(produtoRepository.existsByEmpresaIdAndCodigoInterno(2L, "SKU-001"))
                .thenReturn(true);

        assertThatThrownBy(() -> produtoService.salvar(produto, 2L))
                .isInstanceOf(ProdutoCodigoDuplicadoException.class)
                .hasMessage("Já existe um produto com este código interno na empresa informada.");
    }

    @Test
    void deveRecusarCodigoBarrasDuplicadoNaMesmaEmpresa() {
        EmpresaEntity empresa = criarEmpresa(2L);
        ProdutoEntity produto = criarProduto();
        produto.setCodigoInterno(null);

        when(empresaService.buscarPorId(2L)).thenReturn(empresa);
        when(produtoRepository.existsByEmpresaIdAndCodigoBarras(2L, "7891234567890"))
                .thenReturn(true);

        assertThatThrownBy(() -> produtoService.salvar(produto, 2L))
                .isInstanceOf(ProdutoCodigoDuplicadoException.class)
                .hasMessage("Já existe um produto com este código de barras na empresa informada.");
    }

    @Test
    void deveRecusarValoresNegativos() {
        EmpresaEntity empresa = criarEmpresa(2L);
        ProdutoEntity produto = criarProduto();
        produto.setPrecoVenda(new BigDecimal("-0.01"));

        when(empresaService.buscarPorId(2L)).thenReturn(empresa);

        assertThatThrownBy(() -> produtoService.salvar(produto, 2L))
                .isInstanceOf(ProdutoInvalidoException.class)
                .hasMessage("O preço de venda não pode ser negativo.");
    }

    @Test
    void deveImpedirBuscaDeProdutoDeOutraEmpresa() {
        EmpresaEntity empresa = criarEmpresa(2L);

        when(empresaService.buscarPorId(2L)).thenReturn(empresa);
        when(produtoRepository.findByIdAndEmpresaId(1L, 2L))
                .thenReturn(Optional.empty());

        assertThatThrownBy(() -> produtoService.buscarPorId(1L, 2L))
                .isInstanceOf(ProdutoNotFoundException.class)
                .hasMessage("Produto não encontrado para a empresa informada.");
    }

    @Test
    void devePermitirEditarProdutoComSaldoHistoricamenteNegativoSemAlterarSaldo() {
        ProdutoEntity existente = criarProduto();
        existente.setId(1L);
        existente.setEmpresa(criarEmpresa(2L));
        existente.setEstoqueAtual(new BigDecimal("-3.000"));
        ProdutoEntity dados = criarProduto();
        dados.setNome("Produto editado");
        when(produtoRepository.findByIdAndEmpresaIdWithLock(1L, 2L)).thenReturn(Optional.of(existente));
        when(produtoRepository.existsByEmpresaIdAndCodigoInternoAndIdNot(2L, "SKU-001", 1L)).thenReturn(false);
        when(produtoRepository.existsByEmpresaIdAndCodigoBarrasAndIdNot(2L, "7891234567890", 1L)).thenReturn(false);
        when(produtoRepository.saveAndFlush(any(ProdutoEntity.class))).thenAnswer(invocacao -> invocacao.getArgument(0));

        ProdutoEntity resultado = produtoService.atualizar(1L, dados, 2L);

        assertThat(resultado.getNome()).isEqualTo("Produto editado");
        assertThat(resultado.getEstoqueAtual()).isEqualByComparingTo("-3.000");
    }

    @Test
    void devePersistirImagemComTenantEProdutoERecuperarReferencia() {
        ProdutoEntity produto = criarProduto();
        produto.setId(1L);
        produto.setEmpresa(criarEmpresa(2L));
        var usuario = new br.com.novexa.erp.security.UsuarioAutenticado(3L, "teste", 2L,
                br.com.novexa.erp.entity.PerfilUsuario.ADMIN);
        var arquivo = new org.springframework.mock.web.MockMultipartFile("arquivo", "foto.webp", "image/webp", ImagemWebpTeste.bytes());
        when(produtoRepository.findByIdAndEmpresaId(1L, 2L)).thenReturn(Optional.of(produto));
        when(produtoRepository.findByIdAndEmpresaIdWithLock(1L, 2L)).thenReturn(Optional.of(produto));
        String caminho = "empresas/2/produtos/1/00000000-0000-0000-0000-000000000001.webp";
        when(arquivoStorageService.salvarImagemProduto(2L, 1L, arquivo)).thenReturn(caminho);
        when(produtoRepository.saveAndFlush(produto)).thenReturn(produto);

        ProdutoEntity salvo = produtoService.salvarImagem(1L, arquivo, usuario);

        assertThat(salvo.getImagemPath()).isEqualTo(caminho);
        assertThat(produtoService.buscarPorId(1L, 2L).getImagemPath()).isEqualTo(salvo.getImagemPath());
        verify(arquivoStorageService).salvarImagemProduto(2L, 1L, arquivo);
        verify(catalogoPublicoLojaService).invalidarEmpresa(2L);
    }

    @Test
    void deveSubstituirReferenciaEAgendarLimpezaDaImagemOciAnteriorDepoisDeGravarNova() {
        ProdutoEntity produto = criarProduto();
        produto.setId(1L);
        produto.setEmpresa(criarEmpresa(2L));
        String anterior = "empresas/2/produtos/1/00000000-0000-0000-0000-000000000003.webp";
        String nova = "empresas/2/produtos/1/00000000-0000-0000-0000-000000000004.webp";
        produto.setImagemPath(anterior);
        var usuario = new br.com.novexa.erp.security.UsuarioAutenticado(3L, "teste", 2L,
                br.com.novexa.erp.entity.PerfilUsuario.ADMIN);
        var arquivo = new org.springframework.mock.web.MockMultipartFile("arquivo", "foto.webp", "image/webp",
                ImagemWebpTeste.bytes());
        when(produtoRepository.findByIdAndEmpresaIdWithLock(1L, 2L)).thenReturn(Optional.of(produto));
        when(arquivoStorageService.salvarImagemProduto(2L, 1L, arquivo)).thenReturn(nova);
        when(produtoRepository.saveAndFlush(produto)).thenReturn(produto);

        ProdutoEntity salvo = produtoService.salvarImagem(1L, arquivo, usuario);

        assertThat(salvo.getImagemPath()).isEqualTo(nova);
        org.mockito.InOrder ordem = org.mockito.Mockito.inOrder(arquivoStorageService, produtoRepository, limpezaImagens);
        ordem.verify(arquivoStorageService).salvarImagemProduto(2L, 1L, arquivo);
        ordem.verify(produtoRepository).saveAndFlush(produto);
        ordem.verify(limpezaImagens).agendar(anterior, 2L, 1L);
    }

    @Test
    void escritorLegadoSubstituiPrincipalSobLockEPreservaComplementares() {
        ProdutoEntity produto = criarProduto();
        produto.setId(1L);
        produto.setEmpresa(criarEmpresa(2L));
        String anterior = "empresas/2/produtos/1/00000000-0000-0000-0000-000000000031.webp";
        String nova = "empresas/2/produtos/1/00000000-0000-0000-0000-000000000032.webp";
        produto.setImagemPath(anterior);
        var principal = new br.com.novexa.erp.entity.ProdutoImagemEntity();
        principal.setEmpresaId(2L); principal.setProduto(produto); principal.setPosicao((short) 0);
        principal.setObjetoPath(anterior);
        var complementar = new br.com.novexa.erp.entity.ProdutoImagemEntity();
        complementar.setEmpresaId(2L); complementar.setProduto(produto); complementar.setPosicao((short) 1);
        complementar.setObjetoPath("empresas/2/produtos/1/00000000-0000-0000-0000-000000000033.webp");
        when(produtoRepository.findByIdAndEmpresaIdWithLock(1L, 2L)).thenReturn(Optional.of(produto));
        when(produtoImagens.findAllByEmpresaIdAndProduto_IdOrderByPosicaoAsc(2L, 1L))
                .thenReturn(java.util.List.of(principal, complementar));
        var usuario = new br.com.novexa.erp.security.UsuarioAutenticado(3L, "teste", 2L,
                br.com.novexa.erp.entity.PerfilUsuario.ADMIN);
        var arquivo = new org.springframework.mock.web.MockMultipartFile("arquivo", "foto.webp", "image/webp",
                ImagemWebpTeste.bytes());
        when(arquivoStorageService.salvarImagemProduto(2L, 1L, arquivo)).thenReturn(nova);
        when(produtoRepository.saveAndFlush(produto)).thenReturn(produto);

        produtoService.salvarImagem(1L, arquivo, usuario);

        assertThat(produto.getImagemPath()).isEqualTo(nova);
        assertThat(principal.getObjetoPath()).isEqualTo(nova);
        assertThat(complementar.getObjetoPath()).contains("00000000-0000-0000-0000-000000000033");
        verify(produtoRepository).findByIdAndEmpresaIdWithLock(1L, 2L);
        verify(produtoImagens).saveAndFlush(principal);
        verify(produtoImagens, never()).delete(complementar);
    }

    @Test
    void excluiImagemAnteriorNoCallbackDeCommitSemAgendarCallbackTardio() {
        ProdutoEntity produto = criarProduto();
        produto.setId(1L);
        produto.setEmpresa(criarEmpresa(2L));
        String anterior = "empresas/2/produtos/1/00000000-0000-0000-0000-000000000006.webp";
        String nova = "empresas/2/produtos/1/00000000-0000-0000-0000-000000000007.webp";
        produto.setImagemPath(anterior);
        var usuario = new br.com.novexa.erp.security.UsuarioAutenticado(3L, "teste", 2L,
                br.com.novexa.erp.entity.PerfilUsuario.ADMIN);
        var arquivo = new org.springframework.mock.web.MockMultipartFile("arquivo", "foto.webp", "image/webp",
                ImagemWebpTeste.bytes());
        when(produtoRepository.findByIdAndEmpresaIdWithLock(1L, 2L)).thenReturn(Optional.of(produto));
        when(arquivoStorageService.salvarImagemProduto(2L, 1L, arquivo)).thenReturn(nova);
        when(produtoRepository.saveAndFlush(produto)).thenReturn(produto);
        org.springframework.transaction.support.TransactionSynchronizationManager.initSynchronization();
        try {
            produtoService.salvarImagem(1L, arquivo, usuario);
            var callbacks = org.springframework.transaction.support.TransactionSynchronizationManager
                    .getSynchronizations();
            verify(catalogoPublicoLojaService, never()).invalidarEmpresa(2L);
            callbacks.forEach(org.springframework.transaction.support.TransactionSynchronization::afterCommit);
            callbacks.forEach(callback -> callback.afterCompletion(
                    org.springframework.transaction.support.TransactionSynchronization.STATUS_COMMITTED));

            verify(limpezaImagens).agendar(anterior, 2L, 1L);
            verify(limpezaImagens, never()).agendar(nova, 2L, 1L);
            verify(catalogoPublicoLojaService).invalidarEmpresa(2L);
            assertThat(org.springframework.transaction.support.TransactionSynchronizationManager
                    .getSynchronizations()).hasSize(callbacks.size());
        } finally {
            if (org.springframework.transaction.support.TransactionSynchronizationManager.isSynchronizationActive())
                org.springframework.transaction.support.TransactionSynchronizationManager.clearSynchronization();
        }
    }

    @Test
    void removerImagemInvalidaCatalogoEAgendaExclusaoDaReferenciaAntiga() {
        ProdutoEntity produto = criarProduto();
        produto.setId(1L);
        produto.setEmpresa(criarEmpresa(2L));
        String anterior = "empresas/2/produtos/1/00000000-0000-0000-0000-000000000008.webp";
        produto.setImagemPath(anterior);
        var usuario = new br.com.novexa.erp.security.UsuarioAutenticado(3L, "teste", 2L,
                br.com.novexa.erp.entity.PerfilUsuario.ADMIN);
        when(produtoRepository.findByIdAndEmpresaIdWithLock(1L, 2L)).thenReturn(Optional.of(produto));
        when(produtoRepository.saveAndFlush(produto)).thenReturn(produto);

        ProdutoEntity removido = produtoService.removerImagem(1L, usuario);

        assertThat(removido.getImagemPath()).isNull();
        verify(catalogoPublicoLojaService).invalidarEmpresa(2L);
        verify(limpezaImagens).agendar(anterior, 2L, 1L);
    }

    @Test
    void escritorLegadoAoRemoverPrincipalPromoveComplementarSemApagarOObjeto() {
        ProdutoEntity produto = criarProduto();
        produto.setId(1L);
        produto.setEmpresa(criarEmpresa(2L));
        String anterior = "empresas/2/produtos/1/00000000-0000-0000-0000-000000000034.webp";
        String complementarPath = "empresas/2/produtos/1/00000000-0000-0000-0000-000000000035.webp";
        produto.setImagemPath(anterior);
        var principal = new br.com.novexa.erp.entity.ProdutoImagemEntity();
        principal.setEmpresaId(2L); principal.setProduto(produto); principal.setPosicao((short) 0);
        principal.setObjetoPath(anterior);
        var complementar = new br.com.novexa.erp.entity.ProdutoImagemEntity();
        complementar.setEmpresaId(2L); complementar.setProduto(produto); complementar.setPosicao((short) 1);
        complementar.setObjetoPath(complementarPath);
        when(produtoRepository.findByIdAndEmpresaIdWithLock(1L, 2L)).thenReturn(Optional.of(produto));
        when(produtoImagens.findAllByEmpresaIdAndProduto_IdOrderByPosicaoAsc(2L, 1L))
                .thenReturn(new java.util.ArrayList<>(java.util.List.of(principal, complementar)));
        when(produtoRepository.saveAndFlush(produto)).thenReturn(produto);
        var usuario = new br.com.novexa.erp.security.UsuarioAutenticado(3L, "teste", 2L,
                br.com.novexa.erp.entity.PerfilUsuario.ADMIN);

        ProdutoEntity removido = produtoService.removerImagem(1L, usuario);

        assertThat(removido.getImagemPath()).isEqualTo(complementarPath);
        assertThat(complementar.getPosicao()).isZero();
        verify(produtoImagens).delete(principal);
        verify(produtoImagens).saveAll(java.util.List.of(complementar));
        verify(limpezaImagens).agendar(anterior, 2L, 1L);
        verify(limpezaImagens, never()).agendar(complementarPath, 2L, 1L);
    }

    @Test
    void deveRejeitarArquivoInvalidoOuMaiorQueLimiteAntesDoStorage() {
        ProdutoEntity produto = criarProduto();
        produto.setId(1L);
        produto.setEmpresa(criarEmpresa(2L));
        when(produtoRepository.findByIdAndEmpresaIdWithLock(1L, 2L)).thenReturn(Optional.of(produto));
        var usuario = new br.com.novexa.erp.security.UsuarioAutenticado(3L, "teste", 2L,
                br.com.novexa.erp.entity.PerfilUsuario.ADMIN);
        var tipoInvalido = new org.springframework.mock.web.MockMultipartFile("arquivo", "foto.txt", "text/plain", new byte[]{1});
        assertThatThrownBy(() -> produtoService.salvarImagem(1L, tipoInvalido, usuario))
                .isInstanceOf(ProdutoInvalidoException.class).hasMessage("Envie uma imagem WebP válida.");
        var excedido = new org.springframework.mock.web.MockMultipartFile("arquivo", "foto.webp", "image/webp",
                new byte[(2 * 1024 * 1024) + 1]);
        assertThatThrownBy(() -> produtoService.salvarImagem(1L, excedido, usuario))
                .isInstanceOf(org.springframework.web.multipart.MaxUploadSizeExceededException.class);
        verify(arquivoStorageService, never()).salvarImagemProduto(any(), any(), any());
    }

    @Test
    void deveRejeitarProdutoDeOutraEmpresaAntesDeEnviarImagem() {
        var usuario = new br.com.novexa.erp.security.UsuarioAutenticado(3L, "teste", 2L,
                br.com.novexa.erp.entity.PerfilUsuario.ADMIN);
        var arquivo = new org.springframework.mock.web.MockMultipartFile("arquivo", "foto.webp", "image/webp", ImagemWebpTeste.bytes());
        when(produtoRepository.findByIdAndEmpresaIdWithLock(1L, 2L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> produtoService.salvarImagem(1L, arquivo, usuario))
                .isInstanceOf(ProdutoNotFoundException.class);
        verify(arquivoStorageService, never()).salvarImagemProduto(any(), any(), any());
    }

    @Test
    void deveCompensarUploadSeReferenciaNaoPuderSerPersistida() {
        ProdutoEntity produto = criarProduto();
        produto.setId(1L);
        produto.setEmpresa(criarEmpresa(2L));
        var usuario = new br.com.novexa.erp.security.UsuarioAutenticado(3L, "teste", 2L,
                br.com.novexa.erp.entity.PerfilUsuario.ADMIN);
        var arquivo = new org.springframework.mock.web.MockMultipartFile("arquivo", "foto.webp", "image/webp", ImagemWebpTeste.bytes());
        when(produtoRepository.findByIdAndEmpresaIdWithLock(1L, 2L)).thenReturn(Optional.of(produto));
        String caminho = "empresas/2/produtos/1/00000000-0000-0000-0000-000000000002.webp";
        when(arquivoStorageService.salvarImagemProduto(2L, 1L, arquivo)).thenReturn(caminho);
        org.mockito.Mockito.doThrow(new RuntimeException("falha de persistencia"))
                .when(produtoRepository).saveAndFlush(produto);

        assertThatThrownBy(() -> produtoService.salvarImagem(1L, arquivo, usuario))
                .isInstanceOf(RuntimeException.class).hasMessage("falha de persistencia");
        verify(limpezaImagens).agendar(caminho, 2L, 1L);
    }

    @Test
    void devePreservarReferenciaAnteriorSeArmazenamentoFalhar() {
        ProdutoEntity produto = criarProduto();
        produto.setId(1L);
        produto.setEmpresa(criarEmpresa(2L));
        produto.setImagemPath("empresas/2/produtos/1/00000000-0000-0000-0000-000000000003.webp");
        var usuario = new br.com.novexa.erp.security.UsuarioAutenticado(3L, "teste", 2L,
                br.com.novexa.erp.entity.PerfilUsuario.ADMIN);
        var arquivo = new org.springframework.mock.web.MockMultipartFile("arquivo", "foto.webp", "image/webp", ImagemWebpTeste.bytes());
        when(produtoRepository.findByIdAndEmpresaIdWithLock(1L, 2L)).thenReturn(Optional.of(produto));
        when(arquivoStorageService.salvarImagemProduto(2L, 1L, arquivo))
                .thenThrow(new br.com.novexa.erp.exception.FalhaArmazenamentoException("armazenamento indisponível", null));

        assertThatThrownBy(() -> produtoService.salvarImagem(1L, arquivo, usuario))
                .isInstanceOf(br.com.novexa.erp.exception.FalhaArmazenamentoException.class)
                .hasMessage("armazenamento indisponível");
        assertThat(produto.getImagemPath()).isEqualTo("empresas/2/produtos/1/00000000-0000-0000-0000-000000000003.webp");
        verify(produtoRepository, never()).saveAndFlush(any());
    }

    @Test
    void deveInativarProdutoSemExcluiLoDoBanco() {
        EmpresaEntity empresa = criarEmpresa(2L);
        ProdutoEntity produto = criarProduto();
        produto.setEmpresa(empresa);
        produto.setAtivo(true);

        when(empresaService.buscarPorId(2L)).thenReturn(empresa);
        when(produtoRepository.findByIdAndEmpresaId(1L, 2L))
                .thenReturn(Optional.of(produto));

        var usuario = new br.com.novexa.erp.entity.UsuarioEntity();
        usuario.setEmpresa(empresa);
        when(usuarios.findByIdAndEmpresaId(3L, 2L)).thenReturn(Optional.of(usuario));
        produtoService.inativar(1L, 2L, 3L);

        assertThat(produto.getAtivo()).isFalse();
        verify(produtoRepository).save(produto);
    }

    private EmpresaEntity criarEmpresa(Long id) {
        EmpresaEntity empresa = new EmpresaEntity();
        empresa.setId(id);
        empresa.setAtivo(true);
        return empresa;
    }

    private ProdutoEntity criarProduto() {
        ProdutoEntity produto = new ProdutoEntity();
        produto.setCodigoInterno("sku-001");
        produto.setCodigoBarras("7891234567890");
        produto.setNome("Produto de teste");
        produto.setUnidadeMedida("un");
        produto.setPrecoCusto(new BigDecimal("10.00"));
        produto.setPrecoVenda(new BigDecimal("19.90"));
        produto.setEstoqueAtual(new BigDecimal("10.000"));
        produto.setEstoqueMinimo(new BigDecimal("2.000"));
        produto.setControlaEstoque(true);
        produto.setAtivo(true);
        return produto;
    }

    private ProdutoEntity salvarProdutoComUnidade(String unidadeMedida) {
        EmpresaEntity empresa = criarEmpresa(2L);
        ProdutoEntity produto = criarProduto();
        produto.setUnidadeMedida(unidadeMedida);

        when(empresaService.buscarPorId(2L)).thenReturn(empresa);
        when(produtoRepository.existsByEmpresaIdAndCodigoInterno(2L, "SKU-001")).thenReturn(false);
        when(produtoRepository.existsByEmpresaIdAndCodigoBarras(2L, "7891234567890")).thenReturn(false);
        when(produtoRepository.save(any(ProdutoEntity.class))).thenAnswer(invocacao -> invocacao.getArgument(0));

        return produtoService.salvar(produto, 2L);
    }
}
