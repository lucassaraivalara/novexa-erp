package br.com.novexa.erp.storage;

import br.com.novexa.erp.exception.FalhaArmazenamentoException;
import br.com.novexa.erp.support.ImagemWebpTeste;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.springframework.mock.web.MockMultipartFile;

import java.nio.file.Files;
import java.nio.file.Path;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class LocalFileStorageServiceTest {
    @TempDir
    Path diretorio;

    private LocalFileStorageService storage;

    @BeforeEach
    void configurar() {
        var links = new ProdutoImagemLinkSigner(
                "01234567890123456789012345678901",
                "http://127.0.0.1:8080",
                900);
        storage = new LocalFileStorageService(diretorio.toString(), links);
    }

    @Test
    void gravaLePublicaERemoveImagemNoDiretorioLocal() throws Exception {
        byte[] conteudo = ImagemWebpTeste.bytes();
        var arquivo = new MockMultipartFile("arquivo", "produto.webp", "image/webp", conteudo);

        String chave = storage.salvarImagemProduto(21L, 42L, arquivo);

        assertThat(chave).matches("empresas/21/produtos/42/[0-9a-f-]{36}\\.webp");
        assertThat(Files.readAllBytes(diretorio.resolve(chave))).containsExactly(conteudo);
        assertThat(storage.lerImagem(chave)).containsExactly(conteudo);
        assertThat(storage.obterUrlPublica(chave, 21L, 42L))
                .startsWith("http://127.0.0.1:8080/imagens/produtos/21/42?");

        storage.removerImagem(chave, 21L, 42L);
        assertThat(diretorio.resolve(chave)).doesNotExist();
    }

    @Test
    void rejeitaChavesForaDoProdutoOuDoPadraoLocal() {
        String chaveOutroTenant = "empresas/22/produtos/42/00000000-0000-0000-0000-000000000001.webp";
        String chaveTraversal = "../../outside.webp";

        assertThatThrownBy(() -> storage.obterUrlPublica(chaveOutroTenant, 21L, 42L))
                .isInstanceOf(FalhaArmazenamentoException.class);
        assertThatThrownBy(() -> storage.lerImagem(chaveTraversal))
                .isInstanceOf(FalhaArmazenamentoException.class);
    }
}
