package br.com.novexa.erp.controller;

import br.com.novexa.erp.repository.ProdutoRepository;
import br.com.novexa.erp.repository.ProdutoAuditoriaRepository;
import br.com.novexa.erp.storage.ArquivoStorageService;
import br.com.novexa.erp.storage.ProdutoImagemLinkSigner;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/imagens/produtos")
public class ProdutoImagemController {
    @org.springframework.beans.factory.annotation.Autowired(required = false)
    private br.com.novexa.erp.repository.ProdutoImagemRepository imagens;

    @org.springframework.beans.factory.annotation.Autowired
    private ProdutoAuditoriaRepository auditoria;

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
        var principal = imagens == null ? java.util.Optional.<br.com.novexa.erp.entity.ProdutoImagemEntity>empty()
                : imagens.findFirstByEmpresaIdAndProduto_IdAndPosicao(empresaId, produtoId, (short) 0);
        if (principal.isPresent() && (!java.util.Objects.equals(caminho, principal.get().getObjetoPath())
                || imagemRetirada(empresaId, produtoId, caminho))) {
            throw new org.springframework.web.server.ResponseStatusException(
                    org.springframework.http.HttpStatus.NOT_FOUND);
        }
        byte[] bytes = storage.lerImagem(caminho);
        var produtoAtual = produtos.findByIdAndEmpresaId(produtoId, empresaId)
                .orElseThrow(() -> new org.springframework.web.server.ResponseStatusException(
                        org.springframework.http.HttpStatus.NOT_FOUND));
        var principalAtual = imagens == null ? java.util.Optional.<br.com.novexa.erp.entity.ProdutoImagemEntity>empty()
                : imagens.findFirstByEmpresaIdAndProduto_IdAndPosicao(empresaId, produtoId, (short) 0);
        if (!java.util.Objects.equals(caminho, produtoAtual.getImagemPath())
                || (principalAtual.isPresent() && !java.util.Objects.equals(caminho, principalAtual.get().getObjetoPath()))
                || !links.validar(caminho, empresaId, produtoId, expires, signature)
                || (principalAtual.isPresent() && imagemRetirada(empresaId, produtoId, caminho))) {
            throw new org.springframework.web.server.ResponseStatusException(
                    org.springframework.http.HttpStatus.NOT_FOUND);
        }
        return ResponseEntity.ok()
                .contentType(MediaType.parseMediaType("image/webp"))
                .contentLength(bytes.length)
                .header(HttpHeaders.CACHE_CONTROL, cacheControl(expires))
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
        var imagemAtual = imagens.findWithProdutoById(imagemId)
                .orElseThrow(() -> new org.springframework.web.server.ResponseStatusException(
                        org.springframework.http.HttpStatus.NOT_FOUND));
        if (!java.util.Objects.equals(caminho, imagemAtual.getObjetoPath())
                || !java.util.Objects.equals(empresaId, imagemAtual.getEmpresaId())
                || !java.util.Objects.equals(produtoId, imagemAtual.getProduto().getId())) {
            throw new org.springframework.web.server.ResponseStatusException(
                    org.springframework.http.HttpStatus.NOT_FOUND);
        }
        if (imagemRetirada(empresaId, produtoId, caminho)) {
            throw new org.springframework.web.server.ResponseStatusException(
                    org.springframework.http.HttpStatus.NOT_FOUND);
        }
        byte[] bytes = storage.lerImagem(caminho);
        var imagemDepoisDaLeitura = imagens.findWithProdutoById(imagemId)
                .orElseThrow(() -> new org.springframework.web.server.ResponseStatusException(
                        org.springframework.http.HttpStatus.NOT_FOUND));
        if (!java.util.Objects.equals(caminho, imagemDepoisDaLeitura.getObjetoPath())
                || !java.util.Objects.equals(empresaId, imagemDepoisDaLeitura.getEmpresaId())
                || !java.util.Objects.equals(produtoId, imagemDepoisDaLeitura.getProduto().getId())
                || !links.validarGaleria(imagemId, caminho, empresaId, produtoId, expires, signature)) {
            throw new org.springframework.web.server.ResponseStatusException(
                    org.springframework.http.HttpStatus.NOT_FOUND);
        }
        if (imagemRetirada(empresaId, produtoId, caminho)) {
            throw new org.springframework.web.server.ResponseStatusException(
                    org.springframework.http.HttpStatus.NOT_FOUND);
        }
        return ResponseEntity.ok()
                .contentType(MediaType.parseMediaType("image/webp"))
                .contentLength(bytes.length)
                .header(HttpHeaders.CACHE_CONTROL, cacheControl(expires))
                .header("X-Content-Type-Options", "nosniff")
                .body(bytes);
    }

    private String cacheControl(long expires) {
        long maxAge = links.cachePrivadoMaxAge(expires);
        return maxAge > 0 ? "private, max-age=" + maxAge : "private, no-store, max-age=0";
    }

    private boolean imagemRetirada(Long empresaId, Long produtoId, String objetoPath) {
        return auditoria.existsByEmpresa_IdAndProduto_IdAndCampoAndValorAnteriorAndValorNovo(
                empresaId, produtoId, br.com.novexa.erp.service.ProdutoImagemRetiradaEmergencialService.CAMPO_AUDITORIA,
                objetoPath, br.com.novexa.erp.service.ProdutoImagemRetiradaEmergencialService.ESTADO_RETIRADA);
    }
}
