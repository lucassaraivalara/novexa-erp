package br.com.novexa.erp.controller;

import br.com.novexa.erp.security.recovery.RecuperacaoSenhaService;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/auth/recuperacao")
public class RecuperacaoSenhaController {
    public record Solicitacao(@NotBlank String cpf, @NotBlank @Email String email) { }
    public record Confirmacao(@NotBlank String token, @NotBlank String senha) { }
    public record Estado(boolean habilitada) { }
    public record Mensagem(String mensagem) { }

    private final RecuperacaoSenhaService recuperacao;

    public RecuperacaoSenhaController(RecuperacaoSenhaService recuperacao) {
        this.recuperacao = recuperacao;
    }

    @GetMapping("/disponibilidade")
    public Estado disponibilidade() {
        return new Estado(recuperacao.habilitada());
    }

    @PostMapping("/solicitar")
    public ResponseEntity<Mensagem> solicitar(@Valid @RequestBody Solicitacao pedido, HttpServletRequest request) {
        recuperacao.solicitar(pedido.cpf(), pedido.email(), request.getRemoteAddr());
        return ResponseEntity.status(HttpStatus.ACCEPTED)
                .body(new Mensagem(RecuperacaoSenhaService.MENSAGEM));
    }

    @PostMapping("/confirmar")
    public Mensagem confirmar(@Valid @RequestBody Confirmacao pedido, HttpServletRequest request) {
        recuperacao.confirmar(pedido.token(), pedido.senha(), request.getRemoteAddr());
        return new Mensagem("Senha redefinida. Entre com sua nova senha.");
    }
}
