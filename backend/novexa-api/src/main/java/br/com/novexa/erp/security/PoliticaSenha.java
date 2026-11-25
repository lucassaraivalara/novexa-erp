package br.com.novexa.erp.security;

import java.nio.charset.StandardCharsets;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;

public final class PoliticaSenha {
    private PoliticaSenha() { }
    public static void validar(String senha) {
        if (senha == null || senha.isBlank() || senha.codePointCount(0, senha.length()) < 15
                || senha.getBytes(StandardCharsets.UTF_8).length > 72)
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                    "Use pelo menos 15 caracteres e no m?ximo 72 bytes na nova senha.");
    }
}
