package br.com.novexa.erp.controller;

import br.com.novexa.erp.dto.ProdutoGaleriaResponseDTO;
import br.com.novexa.erp.security.UsuarioAutenticado;
import br.com.novexa.erp.service.ProdutoGaleriaService;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RequestPart;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

import java.util.UUID;

@RestController
@RequestMapping("/produtos/{produtoId}/imagens")
public class ProdutoGaleriaController {
    private final ProdutoGaleriaService galeria;

    public ProdutoGaleriaController(ProdutoGaleriaService galeria) {
        this.galeria = galeria;
    }

    @GetMapping
    public ProdutoGaleriaResponseDTO consultar(@PathVariable Long produtoId,
            @AuthenticationPrincipal UsuarioAutenticado usuario) {
        return galeria.consultar(produtoId, usuario);
    }

    @PostMapping(consumes = org.springframework.http.MediaType.MULTIPART_FORM_DATA_VALUE)
    public ProdutoGaleriaResponseDTO adicionar(@PathVariable Long produtoId,
            @RequestPart("arquivo") MultipartFile arquivo,
            @AuthenticationPrincipal UsuarioAutenticado usuario) {
        return galeria.adicionar(produtoId, arquivo, usuario);
    }

    @PutMapping(value = "/{imagemId}", consumes = org.springframework.http.MediaType.MULTIPART_FORM_DATA_VALUE)
    public ProdutoGaleriaResponseDTO substituir(@PathVariable Long produtoId, @PathVariable UUID imagemId,
            @RequestPart("arquivo") MultipartFile arquivo,
            @AuthenticationPrincipal UsuarioAutenticado usuario) {
        return galeria.substituir(produtoId, imagemId, arquivo, usuario);
    }

    @PatchMapping("/{imagemId}/principal")
    public ProdutoGaleriaResponseDTO definirPrincipal(@PathVariable Long produtoId, @PathVariable UUID imagemId,
            @AuthenticationPrincipal UsuarioAutenticado usuario) {
        return galeria.definirPrincipal(produtoId, imagemId, usuario);
    }

    @PatchMapping("/{imagemId}/posicao")
    public ProdutoGaleriaResponseDTO mover(@PathVariable Long produtoId, @PathVariable UUID imagemId,
            @RequestParam int posicao, @AuthenticationPrincipal UsuarioAutenticado usuario) {
        return galeria.moverComplementar(produtoId, imagemId, posicao, usuario);
    }

    @DeleteMapping("/{imagemId}")
    public ProdutoGaleriaResponseDTO remover(@PathVariable Long produtoId, @PathVariable UUID imagemId,
            @AuthenticationPrincipal UsuarioAutenticado usuario) {
        return galeria.remover(produtoId, imagemId, usuario);
    }
}
