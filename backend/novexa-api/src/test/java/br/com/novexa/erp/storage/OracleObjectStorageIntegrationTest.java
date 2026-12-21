package br.com.novexa.erp.storage;

import br.com.novexa.erp.support.ImagemWebpTeste;
import br.com.novexa.erp.exception.FalhaArmazenamentoException;
import com.oracle.bmc.Region;
import com.oracle.bmc.auth.InstancePrincipalsAuthenticationDetailsProvider;
import com.oracle.bmc.model.BmcException;
import com.oracle.bmc.objectstorage.ObjectStorageClient;
import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockMultipartFile;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.junit.jupiter.api.Assumptions.assumeTrue;

class OracleObjectStorageIntegrationTest {
    private static final String BUCKET_TESTE = "novexa-image-test-v80-20261127";
    private static final String NAMESPACE_TESTE = "gr5dyfbsky1p";
    private static final String REGIAO_TESTE = "sa-saopaulo-1";

    @Test
    void enviaLeEExcluiObjetoEmBucketDeTesteExistente() {
        assumeTrue("true".equalsIgnoreCase(System.getenv("OCI_OBJECT_STORAGE_IT")),
                "Habilite somente com OCI_OBJECT_STORAGE_IT=true e bucket isolado existente.");

        String bucket = System.getenv("OCI_IMAGE_TEST_BUCKET");
        String namespace = System.getenv("OCI_IMAGE_TEST_NAMESPACE");
        String region = System.getenv("OCI_IMAGE_TEST_REGION");
        if (!BUCKET_TESTE.equals(bucket) || !NAMESPACE_TESTE.equals(namespace) || !REGIAO_TESTE.equals(region)) {
            throw new IllegalStateException("OCI de teste só pode apontar ao destino isolado aprovado.");
        }

        ObjectStorageClient client = ObjectStorageClient.builder()
                .build(InstancePrincipalsAuthenticationDetailsProvider.builder().build());
        client.setRegion(Region.fromRegionId(region));
        var storage = new OracleObjectStorageService(client,
                new ProdutoImagemLinkSigner("01234567890123456789012345678901", "https://api.test", 900),
                namespace, bucket, "", "");
        long empresaId = UUID.randomUUID().getMostSignificantBits() & Long.MAX_VALUE;
        long produtoId = UUID.randomUUID().getLeastSignificantBits() & Long.MAX_VALUE;
        List<String> caminhos = new ArrayList<>();
        try {
            var arquivo = new MockMultipartFile("arquivo", "integracao.webp", "image/webp",
                    ImagemWebpTeste.bytes());

            String caminhoAnterior = storage.salvarImagemProduto(empresaId, produtoId, arquivo);
            caminhos.add(caminhoAnterior);
            assertThat(storage.lerImagem(caminhoAnterior)).containsExactly(ImagemWebpTeste.bytes());

            String caminhoAtual = storage.salvarImagemProduto(empresaId, produtoId,
                    new MockMultipartFile("arquivo", "substituta.webp", "image/webp",
                            ImagemWebpTeste.bytes()));
            caminhos.add(caminhoAtual);
            assertThat(caminhoAtual).isNotEqualTo(caminhoAnterior);
            assertThat(storage.lerImagem(caminhoAtual)).containsExactly(ImagemWebpTeste.bytes());

            storage.removerImagem(caminhoAnterior, empresaId, produtoId);
            assertImagemAusente(storage, caminhoAnterior);
        } finally {
            try {
                for (String caminho : caminhos) {
                    storage.removerImagem(caminho, empresaId, produtoId);
                    assertImagemAusente(storage, caminho);
                }
            } finally {
                client.close();
            }
        }
    }

    private void assertImagemAusente(OracleObjectStorageService storage, String caminho) {
        assertThatThrownBy(() -> storage.lerImagem(caminho))
                .isInstanceOfSatisfying(FalhaArmazenamentoException.class, erro -> {
                    assertThat(erro.getCause()).isInstanceOf(BmcException.class);
                    assertThat(((BmcException) erro.getCause()).getStatusCode()).isEqualTo(404);
                });
    }
}
