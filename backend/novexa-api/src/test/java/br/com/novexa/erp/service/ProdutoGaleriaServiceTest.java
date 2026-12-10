package br.com.novexa.erp.service;

import br.com.novexa.erp.entity.EmpresaEntity;
import br.com.novexa.erp.entity.ProdutoEntity;
import br.com.novexa.erp.entity.ProdutoImagemEntity;
import br.com.novexa.erp.repository.ProdutoImagemRepository;
import br.com.novexa.erp.repository.ProdutoAuditoriaRepository;
import br.com.novexa.erp.repository.ProdutoRepository;
import br.com.novexa.erp.security.UsuarioAutenticado;
import br.com.novexa.erp.storage.ArquivoStorageService;
import br.com.novexa.erp.storage.ProdutoImagemLinkSigner;
import br.com.novexa.erp.storage.ProdutoImagemProcessador;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.test.util.ReflectionTestUtils;
import org.springframework.transaction.support.TransactionSynchronizationManager;
import org.springframework.web.server.ResponseStatusException;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class ProdutoGaleriaServiceTest {
    private static final Long EMPRESA_ID = 21L;
    private static final Long PRODUTO_ID = 42L;
    private static final UsuarioAutenticado USUARIO = new UsuarioAutenticado(7L, "sintetico", EMPRESA_ID, null);

    @Mock ProdutoRepository produtos;
    @Mock ProdutoImagemRepository imagens;
    @Mock ProdutoImagemProcessador processador;
    @Mock ArquivoStorageService storage;
    @Mock ProdutoImagemLinkSigner links;
    @Mock ProdutoImagemLimpezaService limpeza;
    @Mock CatalogoPublicoLojaService catalogo;
    @Mock ProdutoAuditoriaRepository auditoria;

    private ProdutoGaleriaService service;
    private ProdutoEntity produto;

    @BeforeEach
    void preparar() {
        service = new ProdutoGaleriaService(produtos, imagens, processador, storage, links, limpeza, catalogo);
        ReflectionTestUtils.setField(service, "auditoria", auditoria);
        EmpresaEntity empresa = new EmpresaEntity();
        empresa.setId(EMPRESA_ID);
        produto = new ProdutoEntity();
        produto.setId(PRODUTO_ID);
        produto.setEmpresa(empresa);
    }

    @Test
    void primeiraImagemTornaSePrincipalESincronizaProjecaoLegada() {
        MockMultipartFile arquivo = arquivo();
        String caminho = caminho(0);
        produtoExistente();
        when(produtos.findByIdAndEmpresaIdWithLock(PRODUTO_ID, EMPRESA_ID)).thenReturn(Optional.of(produto));
        when(imagens.findAllByEmpresaIdAndProduto_IdOrderByPosicaoAsc(EMPRESA_ID, PRODUTO_ID))
                .thenReturn(List.of());
        when(processador.prepararArquivoWebp(arquivo)).thenReturn(arquivo);
        when(storage.salvarImagemProduto(EMPRESA_ID, PRODUTO_ID, arquivo)).thenReturn(caminho);

        service.adicionar(PRODUTO_ID, arquivo, USUARIO);

        ArgumentCaptor<ProdutoImagemEntity> imagem = ArgumentCaptor.forClass(ProdutoImagemEntity.class);
        verify(imagens).saveAndFlush(imagem.capture());
        assertThat(imagem.getValue().getPosicao()).isZero();
        assertThat(imagem.getValue().getObjetoPath()).isEqualTo(caminho);
        assertThat(produto.getImagemPath()).isEqualTo(caminho);
        verify(processador).prepararArquivoWebp(arquivo);
        verify(storage).salvarImagemProduto(EMPRESA_ID, PRODUTO_ID, arquivo);
    }

    @Test
    void galeriaAdministrativaNaoEmiteLinkParaObjetoRetirado() {
        ProdutoImagemEntity retirada = new ProdutoImagemEntity();
        retirada.setEmpresaId(EMPRESA_ID);
        retirada.setProduto(produto);
        retirada.setObjetoPath(caminho(1));
        when(auditoria.existsByEmpresa_IdAndProduto_IdAndCampoAndValorAnteriorAndValorNovo(
                EMPRESA_ID, PRODUTO_ID, "IMAGEM_EMERGENCIAL", retirada.getObjetoPath(), "RETIRADA"))
                .thenReturn(true);

        assertThat(service.urlGaleria(retirada)).isNull();

        verifyNoInteractions(links, storage);
    }

    @Test
    void kitOuComboRecebeImagemNoProdutoMestreSemHerdarGaleriaDeComponentes() {
        produto.setComposto(true);
        MockMultipartFile arquivo = arquivo();
        produtoExistente();
        when(produtos.findByIdAndEmpresaIdWithLock(PRODUTO_ID, EMPRESA_ID)).thenReturn(Optional.of(produto));
        when(imagens.findAllByEmpresaIdAndProduto_IdOrderByPosicaoAsc(EMPRESA_ID, PRODUTO_ID))
                .thenReturn(List.of());
        when(processador.prepararArquivoWebp(arquivo)).thenReturn(arquivo);
        when(storage.salvarImagemProduto(EMPRESA_ID, PRODUTO_ID, arquivo)).thenReturn(caminho(0));

        service.adicionar(PRODUTO_ID, arquivo, USUARIO);

        ArgumentCaptor<ProdutoImagemEntity> imagem = ArgumentCaptor.forClass(ProdutoImagemEntity.class);
        verify(imagens).saveAndFlush(imagem.capture());
        assertThat(imagem.getValue().getProduto()).isSameAs(produto);
        assertThat(imagem.getValue().getProduto().getId()).isEqualTo(PRODUTO_ID);
        verify(imagens, times(3)).findAllByEmpresaIdAndProduto_IdOrderByPosicaoAsc(EMPRESA_ID, PRODUTO_ID);
        verifyNoMoreInteractions(imagens);
    }

    @Test
    void verificaEmpresaAntesDeProcessarArquivo() {
        when(produtos.findByIdAndEmpresaId(PRODUTO_ID, EMPRESA_ID)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.adicionar(PRODUTO_ID, arquivo(), USUARIO))
                .isInstanceOf(ResponseStatusException.class)
                .satisfies(erro -> assertThat(((ResponseStatusException) erro).getStatusCode().value()).isEqualTo(404));

        verifyNoInteractions(processador, storage);
    }

    @Test
    void quartaImagemConhecidaERejeitadaAntesDeProcessamentoOuUpload() {
        produtoExistente();
        when(imagens.findAllByEmpresaIdAndProduto_IdOrderByPosicaoAsc(EMPRESA_ID, PRODUTO_ID))
                .thenReturn(List.of(imagem(0, caminho(0)), imagem(1, caminho(1)), imagem(2, caminho(2))));

        assertThatThrownBy(() -> service.adicionar(PRODUTO_ID, arquivo(), USUARIO))
                .isInstanceOf(ResponseStatusException.class)
                .satisfies(erro -> assertThat(((ResponseStatusException) erro).getStatusCode().value()).isEqualTo(409));

        verifyNoInteractions(processador, storage);
    }

    @Test
    void perdaDePropriedadeAposUploadAgendaCompensacaoSemApagarGaleriaAnterior() {
        String caminhoNovo = caminho(3);
        MockMultipartFile arquivo = arquivo();
        produtoExistente();
        when(imagens.findAllByEmpresaIdAndProduto_IdOrderByPosicaoAsc(EMPRESA_ID, PRODUTO_ID))
                .thenReturn(List.of(imagem(0, caminho(0))));
        when(processador.prepararArquivoWebp(arquivo)).thenReturn(arquivo);
        when(storage.salvarImagemProduto(EMPRESA_ID, PRODUTO_ID, arquivo)).thenReturn(caminhoNovo);
        when(produtos.findByIdAndEmpresaIdWithLock(PRODUTO_ID, EMPRESA_ID)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.adicionar(PRODUTO_ID, arquivo, USUARIO))
                .isInstanceOf(ResponseStatusException.class)
                .satisfies(erro -> assertThat(((ResponseStatusException) erro).getStatusCode().value()).isEqualTo(404));

        verify(limpeza).agendar(caminhoNovo, EMPRESA_ID, PRODUTO_ID);
        verify(imagens, never()).delete(any());
        verify(imagens, never()).saveAndFlush(any());
    }

    @Test
    void rollbackNaConclusaoAgendaObjetoNovoComProdutoParaCompensacao() {
        MockMultipartFile arquivo = arquivo();
        String caminhoNovo = caminho(3);
        produtoExistente();
        when(produtos.findByIdAndEmpresaIdWithLock(PRODUTO_ID, EMPRESA_ID)).thenReturn(Optional.of(produto));
        when(imagens.findAllByEmpresaIdAndProduto_IdOrderByPosicaoAsc(EMPRESA_ID, PRODUTO_ID))
                .thenReturn(List.of());
        when(processador.prepararArquivoWebp(arquivo)).thenReturn(arquivo);
        when(storage.salvarImagemProduto(EMPRESA_ID, PRODUTO_ID, arquivo)).thenReturn(caminhoNovo);

        TransactionSynchronizationManager.initSynchronization();
        try {
            service.adicionar(PRODUTO_ID, arquivo, USUARIO);
            TransactionSynchronizationManager.getSynchronizations().forEach(
                    sincronizacao -> sincronizacao.afterCompletion(
                            org.springframework.transaction.support.TransactionSynchronization.STATUS_ROLLED_BACK));
            verify(limpeza).agendar(caminhoNovo, EMPRESA_ID, PRODUTO_ID);
        } finally {
            TransactionSynchronizationManager.clearSynchronization();
        }
    }

    @Test
    void removerPrincipalPromovePrimeiraComplementarECompactaOrdem() {
        ProdutoImagemEntity principal = imagem(0, caminho(0));
        ProdutoImagemEntity complementar1 = imagem(1, caminho(1));
        ProdutoImagemEntity complementar2 = imagem(2, caminho(2));
        produto.setImagemPath(principal.getObjetoPath());
        List<ProdutoImagemEntity> ordem = new ArrayList<>(List.of(principal, complementar1, complementar2));
        when(produtos.findByIdAndEmpresaIdWithLock(PRODUTO_ID, EMPRESA_ID)).thenReturn(Optional.of(produto));
        when(imagens.findAllByEmpresaIdAndProduto_IdOrderByPosicaoAsc(EMPRESA_ID, PRODUTO_ID))
                .thenAnswer(invocacao -> new ArrayList<>(ordem.stream()
                        .sorted(Comparator.comparingInt(ProdutoImagemEntity::getPosicao)).toList()));
        doAnswer(invocacao -> { ordem.remove(invocacao.getArgument(0)); return null; })
                .when(imagens).delete(principal);
        when(storage.obterUrlPublica(anyString(), eq(EMPRESA_ID), eq(PRODUTO_ID)))
                .thenReturn("https://api.test/imagem");

        service.remover(PRODUTO_ID, principal.getId(), USUARIO);

        assertThat(produto.getImagemPath()).isEqualTo(complementar1.getObjetoPath());
        assertThat(complementar1.getPosicao()).isZero();
        assertThat(complementar2.getPosicao()).isEqualTo((short) 1);
        verify(imagens).delete(principal);
        verify(limpeza).agendar(principal.getObjetoPath(), EMPRESA_ID, PRODUTO_ID);
        verify(catalogo).invalidarEmpresa(EMPRESA_ID);
    }

    @Test
    void promoverComplementarSincronizaPrincipalSemSubstituirObjetos() {
        ProdutoImagemEntity principal = imagem(0, caminho(0));
        ProdutoImagemEntity complementar = imagem(1, caminho(1));
        List<ProdutoImagemEntity> ordem = new ArrayList<>(List.of(principal, complementar));
        when(produtos.findByIdAndEmpresaIdWithLock(PRODUTO_ID, EMPRESA_ID)).thenReturn(Optional.of(produto));
        when(imagens.findAllByEmpresaIdAndProduto_IdOrderByPosicaoAsc(EMPRESA_ID, PRODUTO_ID))
                .thenAnswer(invocacao -> ordem.stream()
                        .sorted(Comparator.comparingInt(ProdutoImagemEntity::getPosicao)).toList());
        when(storage.obterUrlPublica(anyString(), eq(EMPRESA_ID), eq(PRODUTO_ID)))
                .thenReturn("https://api.test/imagem");

        service.definirPrincipal(PRODUTO_ID, complementar.getId(), USUARIO);

        assertThat(complementar.getPosicao()).isZero();
        assertThat(principal.getPosicao()).isEqualTo((short) 1);
        assertThat(produto.getImagemPath()).isEqualTo(complementar.getObjetoPath());
        verify(imagens, never()).delete(any());
        verify(limpeza, never()).agendar(anyString(), anyLong(), any());
    }

    @Test
    void substituiComplementarSemMudarPrincipalEAgendaSomenteReferenciaAntiga() {
        ProdutoImagemEntity principal = imagem(0, caminho(0));
        ProdutoImagemEntity complementar = imagem(1, caminho(1));
        produto.setImagemPath(principal.getObjetoPath());
        MockMultipartFile arquivo = arquivo();
        String novoCaminho = caminho(3);
        when(produtos.findByIdAndEmpresaId(PRODUTO_ID, EMPRESA_ID)).thenReturn(Optional.of(produto));
        when(produtos.findByIdAndEmpresaIdWithLock(PRODUTO_ID, EMPRESA_ID)).thenReturn(Optional.of(produto));
        when(imagens.findAllByEmpresaIdAndProduto_IdOrderByPosicaoAsc(EMPRESA_ID, PRODUTO_ID))
                .thenReturn(List.of(principal, complementar));
        when(imagens.findByIdAndEmpresaIdAndProduto_Id(complementar.getId(), EMPRESA_ID, PRODUTO_ID))
                .thenReturn(Optional.of(complementar));
        when(processador.prepararArquivoWebp(arquivo)).thenReturn(arquivo);
        when(storage.salvarImagemProduto(EMPRESA_ID, PRODUTO_ID, arquivo)).thenReturn(novoCaminho);
        when(storage.obterUrlPublica(anyString(), eq(EMPRESA_ID), eq(PRODUTO_ID)))
                .thenReturn("https://api.test/imagem");

        service.substituir(PRODUTO_ID, complementar.getId(), arquivo, USUARIO);

        assertThat(complementar.getPosicao()).isEqualTo((short) 1);
        assertThat(complementar.getObjetoPath()).isEqualTo(novoCaminho);
        assertThat(produto.getImagemPath()).isEqualTo(principal.getObjetoPath());
        verify(limpeza).agendar(caminho(1), EMPRESA_ID, PRODUTO_ID);
        verify(imagens, never()).delete(any());
    }

    private MockMultipartFile arquivo() {
        return new MockMultipartFile("file", "imagem.png", "image/png", new byte[]{1, 2, 3});
    }

    private void produtoExistente() {
        when(produtos.findByIdAndEmpresaId(PRODUTO_ID, EMPRESA_ID)).thenReturn(Optional.of(produto));
    }

    private ProdutoImagemEntity imagem(int posicao, String caminho) {
        ProdutoImagemEntity imagem = new ProdutoImagemEntity();
        ReflectionTestUtils.setField(imagem, "id", UUID.randomUUID());
        imagem.setEmpresaId(EMPRESA_ID);
        imagem.setProduto(produto);
        imagem.setPosicao((short) posicao);
        imagem.setObjetoPath(caminho);
        return imagem;
    }

    private String caminho(int indice) {
        return "empresas/21/produtos/42/00000000-0000-0000-0000-00000000000" + indice + ".webp";
    }
}
