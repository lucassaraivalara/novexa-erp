package br.com.novexa.erp.storage;

import br.com.novexa.erp.support.ImagemWebpTeste;
import br.com.novexa.erp.exception.FalhaArmazenamentoException;
import br.com.novexa.erp.repository.ProdutoAuditoriaRepository;
import com.oracle.bmc.model.BmcException;
import com.oracle.bmc.objectstorage.ObjectStorageClient;
import com.oracle.bmc.objectstorage.requests.DeleteObjectRequest;
import com.oracle.bmc.objectstorage.requests.GetObjectRequest;
import com.oracle.bmc.objectstorage.requests.PutObjectRequest;
import com.oracle.bmc.objectstorage.responses.GetObjectResponse;
import com.oracle.bmc.objectstorage.responses.PutObjectResponse;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.beans.factory.ObjectProvider;

import java.io.ByteArrayInputStream;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

class OracleObjectStorageServiceTest {
    private ObjectStorageClient client;
    private OracleObjectStorageService storage;

    @BeforeEach
    void configurar() {
        client = mock(ObjectStorageClient.class);
        storage = new OracleObjectStorageService(client,
                new ProdutoImagemLinkSigner("01234567890123456789012345678901", "https://api.test", 900),
                "namespace", "novexa-produto-imagens", "https://legacy.supabase.test", "produtos-antigos");
    }

    @Test
    void gravaLeEExcluiObjetoWebpNaChaveDoTenant() {
        var arquivo = new MockMultipartFile("arquivo", "foto.webp", "image/webp", ImagemWebpTeste.bytes());
        when(client.putObject(any(PutObjectRequest.class))).thenReturn(mock(PutObjectResponse.class));

        String chave = storage.salvarImagemProduto(21L, 42L, arquivo);

        assertThat(chave).matches("empresas/21/produtos/42/[0-9a-f-]{36}\\.webp");
        var put = org.mockito.ArgumentCaptor.forClass(PutObjectRequest.class);
        verify(client).putObject(put.capture());
        assertThat(put.getValue().getNamespaceName()).isEqualTo("namespace");
        assertThat(put.getValue().getBucketName()).isEqualTo("novexa-produto-imagens");
        assertThat(put.getValue().getContentType()).isEqualTo("image/webp");
        assertThat(put.getValue().getContentLength()).isEqualTo((long) ImagemWebpTeste.bytes().length);

        var response = mock(GetObjectResponse.class);
        when(response.getContentLength()).thenReturn((long) ImagemWebpTeste.bytes().length);
        when(response.getInputStream()).thenReturn(new ByteArrayInputStream(ImagemWebpTeste.bytes()));
        when(client.getObject(any(GetObjectRequest.class))).thenReturn(response);
        assertThat(storage.lerImagem(chave)).containsExactly(ImagemWebpTeste.bytes());

        storage.removerImagem(chave, 21L, 42L);
        var delete = org.mockito.ArgumentCaptor.forClass(DeleteObjectRequest.class);
        verify(client).deleteObject(delete.capture());
        assertThat(delete.getValue().getObjectName()).isEqualTo(chave);
    }

    @Test
    void conservaLeituraLegadaDoSupabaseESemCriarUrlDiretaParaOci() {
        String legado = "empresa-21/produto-42/" + UUID.randomUUID() + ".png";
        assertThat(storage.obterUrlPublica(legado, 21L, 42L))
                .isEqualTo("https://legacy.supabase.test/storage/v1/object/public/produtos-antigos/" + legado);
        assertThat(storage.obterUrlPublica(legado, 22L, 42L)).isNull();

        when(client.putObject(any(PutObjectRequest.class))).thenReturn(mock(PutObjectResponse.class));
        String novaChave = storage.salvarImagemProduto(21L, 42L,
                new MockMultipartFile("arquivo", "foto.webp", "image/webp", ImagemWebpTeste.bytes()));
        assertThat(storage.obterUrlPublica(novaChave, 21L, 42L)).startsWith("https://api.test/imagens/produtos/21/42?");
    }

    @Test
    void naoEmiteNovaUrlQuandoObjetoEstaRetiradoEmergencialmente() {
        String path = "empresas/21/produtos/42/01234567-89ab-cdef-0123-456789abcdef.webp";
        var auditoria = mock(ProdutoAuditoriaRepository.class);
        org.springframework.test.util.ReflectionTestUtils.setField(storage, "auditoria", auditoria);
        when(auditoria.existsByEmpresa_IdAndProduto_IdAndCampoAndValorAnteriorAndValorNovo(
                21L, 42L, "IMAGEM_EMERGENCIAL", path, "RETIRADA")).thenReturn(true);

        assertThat(storage.obterUrlPublica(path, 21L, 42L)).isNull();
        verifyNoInteractions(client);
    }

    @Test
    void bloqueiaChaveOciQueNaoPertenceAoProdutoInformado() {
        String chave = "empresas/21/produtos/42/" + UUID.randomUUID() + ".webp";
        org.assertj.core.api.Assertions.assertThatThrownBy(() -> storage.obterUrlPublica(chave, 22L, 42L))
                .isInstanceOf(br.com.novexa.erp.exception.FalhaArmazenamentoException.class);
        assertThatThrownBy(() -> storage.removerImagem(chave, 22L, 42L))
                .isInstanceOf(FalhaArmazenamentoException.class);
        verify(client, never()).deleteObject(any(DeleteObjectRequest.class));
    }

    @Test
    void preservaStatusOciECompensaUploadQueFalhouComRespostaAmbigua() {
        when(client.putObject(any(PutObjectRequest.class)))
                .thenThrow(new BmcException(403, "NotAuthorized", "forbidden", "request-1"));
        var arquivo = new MockMultipartFile("arquivo", "foto.webp", "image/webp", ImagemWebpTeste.bytes());

        assertThatThrownBy(() -> storage.salvarImagemProduto(21L, 42L, arquivo))
                .isInstanceOf(FalhaArmazenamentoException.class)
                .hasMessageContaining("HTTP 403");
        verify(client).deleteObject(any(DeleteObjectRequest.class));
    }

    @Test
    void registraCompensacaoDuravelQuandoExclusaoDoUploadAmbiguoTambemFalha() {
        var limpeza = mock(br.com.novexa.erp.service.ProdutoImagemLimpezaService.class);
        @SuppressWarnings("unchecked")
        ObjectProvider<br.com.novexa.erp.service.ProdutoImagemLimpezaService> provider = mock(ObjectProvider.class);
        when(provider.getObject()).thenReturn(limpeza);
        storage.setLimpezaImagens(provider);
        when(client.putObject(any(PutObjectRequest.class)))
                .thenThrow(new BmcException(500, "StorageError", "upstream", "request-4"));
        when(client.deleteObject(any(DeleteObjectRequest.class)))
                .thenThrow(new BmcException(500, "StorageError", "upstream", "request-5"));

        var arquivo = new MockMultipartFile("arquivo", "foto.webp", "image/webp", ImagemWebpTeste.bytes());
        assertThatThrownBy(() -> storage.salvarImagemProduto(21L, 42L, arquivo))
                .isInstanceOf(FalhaArmazenamentoException.class)
                .hasMessageContaining("HTTP 500");

        var chave = org.mockito.ArgumentCaptor.forClass(String.class);
        verify(limpeza).agendar(chave.capture(), org.mockito.ArgumentMatchers.eq(21L),
                org.mockito.ArgumentMatchers.eq(42L));
        assertThat(chave.getValue()).matches("empresas/21/produtos/42/[0-9a-f-]{36}\\.webp");
    }

    @Test
    void consideraExclusaoOci404ComoJaLimpa() {
        String chave = "empresas/21/produtos/42/00000000-0000-0000-0000-000000000006.webp";
        when(client.deleteObject(any(DeleteObjectRequest.class)))
                .thenThrow(new BmcException(404, "ObjectNotFound", "missing", "request-6"));

        org.assertj.core.api.Assertions.assertThatCode(() -> storage.removerImagem(chave, 21L, 42L))
                .doesNotThrowAnyException();
    }

    @Test
    void identificaTimeoutDoSdkComoTempoEsgotadoSemClassificarComoApiIndisponivel() {
        when(client.putObject(any(PutObjectRequest.class)))
                .thenThrow(new BmcException(true, "timeout", new java.net.SocketTimeoutException(), "request-2"));
        var arquivo = new MockMultipartFile("arquivo", "foto.webp", "image/webp", ImagemWebpTeste.bytes());

        assertThatThrownBy(() -> storage.salvarImagemProduto(21L, 42L, arquivo))
                .isInstanceOf(FalhaArmazenamentoException.class)
                .hasMessageContaining("tempo limite excedido");
    }

    @ParameterizedTest
    @ValueSource(ints = {404, 500})
    void preservaStatusHttpDoServicoOciNaFalhaDeLeitura(int status) {
        String chave = "empresas/21/produtos/42/00000000-0000-0000-0000-000000000005.webp";
        when(client.getObject(any(GetObjectRequest.class)))
                .thenThrow(new BmcException(status, "StorageError", "upstream", "request-3"));

        assertThatThrownBy(() -> storage.lerImagem(chave))
                .isInstanceOf(FalhaArmazenamentoException.class)
                .hasMessageContaining("HTTP " + status);
    }
}
