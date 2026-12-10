package br.com.novexa.erp.storage;

import org.junit.jupiter.api.Test;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class ProdutoImagemLinkSignerTest {
    private static final String SECRET = "01234567890123456789012345678901";
    private static final String PATH = "empresas/21/produtos/42/00000000-0000-0000-0000-000000000001.webp";
    private static final Instant NOW = Instant.parse("2026-12-10T12:00:00Z");

    @Test
    void aceitaSomenteConfiguracoesPositivasAteNovecentosSegundos() {
        for (long ttl : new long[]{1, 59, 300, 900}) {
            assertThat(new ProdutoImagemLinkSigner(SECRET, "https://api.test", ttl, clock(NOW)))
                    .isNotNull();
        }
        for (long ttl : new long[]{Long.MIN_VALUE, -1, 0, 901, Long.MAX_VALUE}) {
            assertThatThrownBy(() -> new ProdutoImagemLinkSigner(SECRET, "https://api.test", ttl, clock(NOW)))
                    .isInstanceOf(IllegalArgumentException.class);
        }
    }

    @Test
    void assinaturaVenceNoInstanteDefinidoERejeitaAdulteracaoOuPrazoAcimaDoTeto() {
        var signer = new ProdutoImagemLinkSigner(SECRET, "https://api.test", 900, clock(NOW));
        assertThat(signer.urlAssinado(PATH, 22L, 42L)).isNull();
        assertThat(signer.urlAssinado("empresas/21/produtos/43/00000000-0000-0000-0000-000000000001.webp",
                21L, 42L)).isNull();
        long expires = NOW.plusSeconds(900).getEpochSecond();
        String url = signer.urlAssinado(PATH, 21L, 42L).url();
        String signature = parametro(url, "signature");

        assertThat(signer.validar(PATH, 21L, 42L, expires, signature)).isTrue();
        assertThat(signer.validar(PATH, 22L, 42L, expires, signature)).isFalse();
        assertThat(signer.validar(PATH + "x", 21L, 42L, expires, signature)).isFalse();
        assertThat(signer.validar(PATH, 21L, 42L, expires + 1, signature)).isFalse();
        assertThat(signer.validar(PATH, 21L, 42L, NOW.getEpochSecond(), signature)).isFalse();
        assertThat(signer.validar(PATH, 21L, 42L, expires, signature + "x")).isFalse();
    }

    @Test
    void cachePrivadoNuncaExcedeTrezentosSegundosNemAValidadeRestante() {
        var signer = new ProdutoImagemLinkSigner(SECRET, "https://api.test", 900, clock(NOW));
        long agora = NOW.getEpochSecond();

        assertThat(signer.cachePrivadoMaxAge(agora + 901)).isEqualTo(300);
        assertThat(signer.cachePrivadoMaxAge(agora + 37)).isEqualTo(37);
        assertThat(signer.cachePrivadoMaxAge(agora)).isZero();
        assertThat(signer.cachePrivadoMaxAge(agora - 1)).isZero();

        var expirando = new ProdutoImagemLinkSigner(SECRET, "https://api.test", 900,
                Clock.offset(clock(NOW), Duration.ofMillis(500)));
        assertThat(expirando.cachePrivadoMaxAge(agora + 1)).isZero();
    }

    private Clock clock(Instant instant) {
        return Clock.fixed(instant, ZoneOffset.UTC);
    }

    private String parametro(String url, String name) {
        return java.util.Arrays.stream(java.net.URI.create(url).getRawQuery().split("&"))
                .filter(item -> item.startsWith(name + "="))
                .findFirst().orElseThrow().substring(name.length() + 1);
    }
}
