package br.com.novexa.erp.controller;

import br.com.novexa.erp.entity.EmpresaEntity;
import br.com.novexa.erp.entity.ProdutoEntity;
import br.com.novexa.erp.entity.ProdutoImagemEntity;
import br.com.novexa.erp.repository.ProdutoImagemRepository;
import br.com.novexa.erp.repository.ProdutoRepository;
import br.com.novexa.erp.storage.ArquivoStorageService;
import br.com.novexa.erp.storage.ProdutoImagemLinkSigner;
import org.junit.jupiter.api.Test;
import org.springframework.test.util.ReflectionTestUtils;
import org.springframework.web.server.ResponseStatusException;

import java.net.URI;
import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.*;

class ProdutoImagemGaleriaControllerTest {
    private static final String SECRET = "01234567890123456789012345678901";
    private static final String CAMINHO = "empresas/21/produtos/42/00000000-0000-0000-0000-000000000001.webp";

    @Test
    void urlAssinadaContinuaUsavelAteExpiracaoMesmoSeElegibilidadeMudar() {
        UUID imagemId = UUID.randomUUID();
        ProdutoEntity produto = new ProdutoEntity();
        produto.setId(42L);
        produto.setAtivo(false);
        EmpresaEntity empresa = new EmpresaEntity();
        empresa.setId(21L);
        produto.setEmpresa(empresa);
        ProdutoImagemEntity imagem = new ProdutoImagemEntity();
        ReflectionTestUtils.setField(imagem, "id", imagemId);
        imagem.setEmpresaId(21L);
        imagem.setProduto(produto);
        imagem.setObjetoPath(CAMINHO);

        ProdutoImagemRepository imagens = mock(ProdutoImagemRepository.class);
        ArquivoStorageService storage = mock(ArquivoStorageService.class);
        ProdutoImagemLinkSigner signer = new ProdutoImagemLinkSigner(SECRET, "https://api.test", 900);
        when(imagens.findWithProdutoById(imagemId)).thenReturn(Optional.of(imagem));
        when(storage.lerImagem(CAMINHO)).thenReturn(new byte[]{1, 2, 3});
        ProdutoImagemController controller = controller(imagens, storage, signer);
        var url = signer.urlGaleria(imagemId, CAMINHO, 21L, 42L).url();

        var resposta = controller.obterImagemGaleria(imagemId, expiraEm(url), assinatura(url));

        assertThat(resposta.getStatusCode().value()).isEqualTo(200);
        assertThat(resposta.getHeaders().getCacheControl()).contains("private", "max-age=300");
        assertThat(resposta.getBody()).containsExactly(1, 2, 3);
        verify(storage).lerImagem(CAMINHO);
    }

    @Test
    void urlDeComplementarRemovidaFalhaNaOrigemMesmoAntesDaExpiracao() {
        UUID imagemId = UUID.randomUUID();
        ProdutoImagemRepository imagens = mock(ProdutoImagemRepository.class);
        ArquivoStorageService storage = mock(ArquivoStorageService.class);
        ProdutoImagemLinkSigner signer = new ProdutoImagemLinkSigner(SECRET, "https://api.test", 900);
        when(imagens.findWithProdutoById(imagemId)).thenReturn(Optional.empty());
        ProdutoImagemController controller = controller(imagens, storage, signer);
        var url = signer.urlGaleria(imagemId, CAMINHO, 21L, 42L).url();

        assertThatThrownBy(() -> controller.obterImagemGaleria(imagemId, expiraEm(url), assinatura(url)))
                .isInstanceOf(ResponseStatusException.class)
                .satisfies(erro -> assertThat(((ResponseStatusException) erro).getStatusCode().value()).isEqualTo(404));
        verifyNoInteractions(storage);
    }

    private ProdutoImagemController controller(ProdutoImagemRepository imagens, ArquivoStorageService storage,
            ProdutoImagemLinkSigner signer) {
        ProdutoImagemController controller = new ProdutoImagemController(mock(ProdutoRepository.class), storage, signer);
        ReflectionTestUtils.setField(controller, "imagens", imagens);
        return controller;
    }

    private long expiraEm(String url) {
        return Long.parseLong(parametro(url, "expires"));
    }

    private String assinatura(String url) {
        return parametro(url, "signature");
    }

    private String parametro(String url, String nome) {
        return java.util.Arrays.stream(URI.create(url).getRawQuery().split("&"))
                .filter(item -> item.startsWith(nome + "="))
                .findFirst().orElseThrow().substring(nome.length() + 1);
    }
}
