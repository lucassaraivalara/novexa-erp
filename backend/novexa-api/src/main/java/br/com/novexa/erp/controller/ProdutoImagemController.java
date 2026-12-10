package br.com.novexa.erp.controller;

import br.com.novexa.erp.repository.ProdutoRepository;
import br.com.novexa.erp.storage.ArquivoStorageService;
import br.com.novexa.erp.storage.ProdutoImagemLinkSigner;
import org.springframework.http.CacheControl;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.time.Duration;

@RestController
@RequestMapping("/imagens/produtos")
public class ProdutoImagemController {
    @org.springframework.beans.factory.annotation.Autowired(required = false)
    private br.com.novexa.erp.repository.ProdutoImagemRepository imagens;

    private final ProdutoRepository produtos;
    private final ArquivoStorageService storage;
    private final ProdutoImagemLinkSigner links;

    public ProdutoImagemController(ProdutoRepository produtos, ArquivoStorageService storage,
                                   ProdutoImagemLinkSigner links) {
        this.produtos = produtos;
        this.storage = storage;
        this.links = links;
    }

    @GetMapping(value = "/{empresaId}/{produtoId}", produces = "image/webp")
    public ResponseEntity<byte[]> obterImagem(@PathVariable Long empresaId, @PathVariable Long produtoId,
                                               @RequestParam long expires, @RequestParam String signature) {
        var produto = produtos.findByIdAndEmpresaId(produtoId, empresaId)
                .orElseThrow(() -> new org.springframework.web.server.ResponseStatusException(
                        org.springframework.http.HttpStatus.NOT_FOUND));
        String caminho = produto.getImagemPath();
        if (!links.validar(caminho, empresaId, produtoId, expires, signature)) {
            throw new org.springframework.web.server.ResponseStatusException(
                    org.springframework.http.HttpStatus.NOT_FOUND);
        }
        byte[] bytes = storage.lerImagem(caminho);
        return ResponseEntity.ok()
                .contentType(MediaType.parseMediaType("image/webp"))
                .contentLength(bytes.length)
                .cacheControl(CacheControl.maxAge(Duration.ofMinutes(5)).cachePrivate())
                .header("X-Content-Type-Options", "nosniff")
                .body(bytes);
    }

    @GetMapping(value = "/galeria/{imagemId}", produces = "image/webp")
    public ResponseEntity<byte[]> obterImagemGaleria(@PathVariable java.util.UUID imagemId,
            @RequestParam long expires, @RequestParam String signature) {
        if (imagens == null) {
            throw new org.springframework.web.server.ResponseStatusException(
                    org.springframework.http.HttpStatus.NOT_FOUND);
        }
        var imagem = imagens.findWithProdutoById(imagemId)
                .orElseThrow(() -> new org.springframework.web.server.ResponseStatusException(
                        org.springframework.http.HttpStatus.NOT_FOUND));
        Long empresaId = imagem.getEmpresaId();
        Long produtoId = imagem.getProduto().getId();
        String caminho = imagem.getObjetoPath();
        if (!links.validarGaleria(imagemId, caminho, empresaId, produtoId, expires, signature)) {
            throw new org.springframework.web.server.ResponseStatusException(
                    org.springframework.http.HttpStatus.NOT_FOUND);
        }
        byte[] bytes = storage.lerImagem(caminho);
        return ResponseEntity.ok()
                .contentType(MediaType.parseMediaType("image/webp"))
                .contentLength(bytes.length)
                .cacheControl(CacheControl.maxAge(Duration.ofMinutes(5)).cachePrivate())
                .header("X-Content-Type-Options", "nosniff")
                .body(bytes);
    }
}
