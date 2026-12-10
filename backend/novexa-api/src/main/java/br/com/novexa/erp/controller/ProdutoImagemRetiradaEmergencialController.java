package br.com.novexa.erp.controller;

import br.com.novexa.erp.dto.ProdutoImagemRetiradaEmergencialRequestDTO;
import br.com.novexa.erp.security.UsuarioAutenticado;
import br.com.novexa.erp.service.ProdutoImagemRetiradaEmergencialService;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.UUID;

@RestController
@RequestMapping("/produtos/{produtoId}/imagens/{imagemId}/retirada-emergencial")
public class ProdutoImagemRetiradaEmergencialController {
    private final ProdutoImagemRetiradaEmergencialService retirada;

    public ProdutoImagemRetiradaEmergencialController(ProdutoImagemRetiradaEmergencialService retirada) {
        this.retirada = retirada;
    }

    @PostMapping
    public ResponseEntity<Void> retirar(@PathVariable Long produtoId, @PathVariable UUID imagemId,
            @Valid @RequestBody ProdutoImagemRetiradaEmergencialRequestDTO pedido,
            @AuthenticationPrincipal UsuarioAutenticado usuario) {
        var resultado = retirada.retirar(produtoId, imagemId, pedido.motivo(), usuario);
        if (resultado == ProdutoImagemRetiradaEmergencialService.Resultado.ORIGEM_EXTERNA_PENDENTE) {
            return ResponseEntity.accepted().build();
        }
        return ResponseEntity.noContent().build();
    }
}
