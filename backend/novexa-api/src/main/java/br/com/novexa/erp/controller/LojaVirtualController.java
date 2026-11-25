package br.com.novexa.erp.controller;

import br.com.novexa.erp.dto.LojaVirtualAtualizarRequestDTO;
import br.com.novexa.erp.dto.LojaVirtualCriarRequestDTO;
import br.com.novexa.erp.dto.LojaVirtualResponseDTO;
import br.com.novexa.erp.dto.LojaVirtualSituacaoRequestDTO;
import br.com.novexa.erp.dto.PaginaResponseDTO;
import br.com.novexa.erp.security.UsuarioAutenticado;
import br.com.novexa.erp.service.LojaVirtualService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/lojas-virtuais")
public class LojaVirtualController {
    private final LojaVirtualService service;

    public LojaVirtualController(LojaVirtualService service) {
        this.service = service;
    }

    @GetMapping
    public PaginaResponseDTO<LojaVirtualResponseDTO> listar(
            @RequestParam(required = false) Boolean ativo,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "25") int size,
            @RequestParam(defaultValue = "nome,asc") String sort,
            @AuthenticationPrincipal UsuarioAutenticado usuario) {
        return service.listar(usuario.empresaId(), ativo, page, size, sort);
    }

    @GetMapping("/{id}")
    public LojaVirtualResponseDTO consultar(
            @PathVariable Long id,
            @AuthenticationPrincipal UsuarioAutenticado usuario) {
        return service.consultar(id, usuario.empresaId());
    }

    @PostMapping
    public ResponseEntity<LojaVirtualResponseDTO> criar(
            @Valid @RequestBody LojaVirtualCriarRequestDTO pedido,
            @AuthenticationPrincipal UsuarioAutenticado usuario) {
        return ResponseEntity.status(HttpStatus.CREATED).body(service.criar(usuario.empresaId(), pedido));
    }

    @PutMapping("/{id}")
    public LojaVirtualResponseDTO atualizar(
            @PathVariable Long id,
            @Valid @RequestBody LojaVirtualAtualizarRequestDTO pedido,
            @AuthenticationPrincipal UsuarioAutenticado usuario) {
        return service.atualizar(id, usuario.empresaId(), pedido);
    }

    @PatchMapping("/{id}/situacao")
    public LojaVirtualResponseDTO alterarSituacao(
            @PathVariable Long id,
            @Valid @RequestBody LojaVirtualSituacaoRequestDTO pedido,
            @AuthenticationPrincipal UsuarioAutenticado usuario) {
        return service.alterarSituacao(id, usuario.empresaId(), pedido.ativo());
    }
}
