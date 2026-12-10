package br.com.novexa.erp.service;

import br.com.novexa.erp.entity.ProdutoImagemLimpezaPendenteEntity;
import br.com.novexa.erp.repository.ProdutoImagemLimpezaPendenteRepository;
import br.com.novexa.erp.repository.ProdutoImagemRepository;
import br.com.novexa.erp.repository.ProdutoRepository;
import br.com.novexa.erp.storage.ArquivoStorageService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.test.util.ReflectionTestUtils;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.TransactionStatus;

import java.util.List;
import java.util.Optional;
import java.util.concurrent.atomic.AtomicReference;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class ProdutoImagemLimpezaServiceTest {
    private final ProdutoImagemLimpezaPendenteRepository pendencias = mock(ProdutoImagemLimpezaPendenteRepository.class);
    private final ProdutoRepository produtos = mock(ProdutoRepository.class);
    private final ProdutoImagemRepository imagens = mock(ProdutoImagemRepository.class);
    private final ArquivoStorageService storage = mock(ArquivoStorageService.class);
    private final PlatformTransactionManager transactionManager = mock(PlatformTransactionManager.class);
    private final AtomicReference<ProdutoImagemLimpezaPendenteEntity> tarefa = new AtomicReference<>();
    private ProdutoImagemLimpezaService limpeza;

    @BeforeEach
    void configurar() {
        when(transactionManager.getTransaction(any())).thenReturn(mock(TransactionStatus.class));
        when(pendencias.findByChaveObjeto(anyString())).thenAnswer(inv -> Optional.ofNullable(tarefa.get()));
        when(pendencias.save(any())).thenAnswer(inv -> {
            var salva = (ProdutoImagemLimpezaPendenteEntity) inv.getArgument(0);
            ReflectionTestUtils.setField(salva, "id", 11L);
            tarefa.set(salva);
            return salva;
        });
        when(pendencias.findById(anyLong())).thenAnswer(inv -> Optional.ofNullable(tarefa.get()));
        when(pendencias.findTop25ByProximaTentativaEmLessThanEqualOrderByCriadaEmAsc(any(), any()))
                .thenAnswer(inv -> tarefa.get() == null ? List.of() : List.of(tarefa.get()));
        org.mockito.Mockito.doAnswer(inv -> {
            tarefa.set(null);
            return null;
        }).when(pendencias).deleteById(11L);
        when(produtos.existsByImagemPath(anyString())).thenReturn(false);
        limpeza = new ProdutoImagemLimpezaService(pendencias, produtos, storage, transactionManager);
        ReflectionTestUtils.setField(limpeza, "imagens", imagens);
    }

    @Test
    void mantémTarefaDurávelQuandoExclusãoFalhaEReprocessaDepois() {
        String chave = "empresas/21/produtos/42/00000000-0000-0000-0000-000000000001.webp";
        doThrow(new br.com.novexa.erp.exception.FalhaArmazenamentoException("falha OCI",
                new com.oracle.bmc.model.BmcException(500, "StorageError", "upstream", "cleanup-1")))
                .when(storage).removerImagem(chave, 21L, 42L);

        limpeza.agendar(chave, 21L, 42L);

        assertThat(tarefa.get()).isNotNull();
        assertThat(tarefa.get().getTentativas()).isEqualTo(1);
        assertThat(tarefa.get().getProximaTentativaEm()).isAfter(java.time.LocalDateTime.now());
        assertThat(tarefa.get().getUltimoErro()).isEqualTo("OCI_HTTP_500");

        org.mockito.Mockito.doNothing().when(storage).removerImagem(chave, 21L, 42L);
        limpeza.reprocessarPendentes();

        assertThat(tarefa.get()).isNull();
        verify(storage, org.mockito.Mockito.times(2)).removerImagem(chave, 21L, 42L);
        verify(produtos, org.mockito.Mockito.times(2)).findByIdAndEmpresaIdWithLock(42L, 21L);
    }

    @Test
    void nãoExcluiObjetoAindaReferenciadoPorProduto() {
        String chave = "empresas/21/produtos/42/00000000-0000-0000-0000-000000000002.webp";
        when(produtos.existsByImagemPath(chave)).thenReturn(true);

        limpeza.agendar(chave, 21L, 42L);

        verify(storage, never()).removerImagem(anyString(), anyLong(), anyLong());
        assertThat(tarefa.get()).isNull();
    }

    @Test
    void preservaObjetoComReferenciaNaGaleria() {
        String chave = "empresas/21/produtos/42/00000000-0000-0000-0000-000000000005.webp";
        when(imagens.existsByObjetoPath(chave)).thenReturn(true);

        limpeza.agendar(chave, 21L, 42L);

        verify(storage, never()).removerImagem(anyString(), anyLong(), anyLong());
        verify(produtos).findByIdAndEmpresaIdWithLock(42L, 21L);
        verify(imagens).existsByObjetoPath(chave);
        assertThat(tarefa.get()).isNull();
    }

    @Test
    void ignoraReferenciasLegadasOuComTenantDivergente() {
        limpeza.agendar("empresa-21/produto-42/00000000-0000-0000-0000-000000000003.png", 21L, 42L);
        limpeza.agendar("empresas/21/produtos/42/00000000-0000-0000-0000-000000000004.webp", 22L, 42L);

        verify(pendencias, never()).save(any());
        verify(storage, never()).removerImagem(anyString(), anyLong(), anyLong());
    }
}
