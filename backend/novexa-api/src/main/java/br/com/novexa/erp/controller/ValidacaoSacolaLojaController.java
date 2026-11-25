package br.com.novexa.erp.controller;

import br.com.novexa.erp.dto.ValidacaoSacolaLojaRequestDTO;
import br.com.novexa.erp.dto.ValidacaoSacolaLojaResponseDTO;
import br.com.novexa.erp.service.ValidacaoSacolaLojaService;
import jakarta.validation.Valid;
import org.springframework.http.CacheControl;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.UUID;

@RestController
@RequestMapping("/v1/public/lojas/{publicId}")
public class ValidacaoSacolaLojaController {
    private final ValidacaoSacolaLojaService validacao;

    public ValidacaoSacolaLojaController(ValidacaoSacolaLojaService validacao) {
        this.validacao = validacao;
    }

    @PostMapping("/validacao-sacola")
    public ResponseEntity<ValidacaoSacolaLojaResponseDTO> validar(@PathVariable UUID publicId,
            @Valid @RequestBody ValidacaoSacolaLojaRequestDTO pedido) {
        return ResponseEntity.ok().cacheControl(CacheControl.noStore())
                .body(validacao.validar(publicId, pedido));
    }
}
