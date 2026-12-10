package br.com.novexa.erp.storage;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;

import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.Base64;
import java.util.UUID;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

@Component
public class ProdutoImagemLinkSigner {
    private static final String PREFIXO_OCI = "empresas/";
    private static final long VALIDADE_MAXIMA_SEGUNDOS = 900;
    private static final long CACHE_MAXIMO_SEGUNDOS = 300;
    private static final Pattern CAMINHO_PRODUTO = Pattern.compile(
            "^empresas/(\\d+)/produtos/(\\d+)/[0-9a-f]{8}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{12}\\.webp$");
    private final byte[] chave;
    private final String baseUrl;
    private final long validadeSegundos;
    private final Clock clock;

    public record LinkAssinado(String url, Instant expiraEm) { }

    @Autowired
    public ProdutoImagemLinkSigner(
            @Value("${novexa.jwt.secret}") String chave,
            @Value("${novexa.api.public-base-url}") String baseUrl,
            @Value("${novexa.images.url-ttl-seconds:900}") long validadeSegundos) {
        this(chave, baseUrl, validadeSegundos, Clock.systemUTC());
    }

    ProdutoImagemLinkSigner(String chave, String baseUrl, long validadeSegundos, Clock clock) {
        this.chave = chave.getBytes(StandardCharsets.UTF_8);
        this.baseUrl = baseUrl.replaceAll("/+$", "");
        this.validadeSegundos = validadeSegundos;
        this.clock = clock;
        if (this.chave.length < 32 || validadeSegundos < 1
                || validadeSegundos > VALIDADE_MAXIMA_SEGUNDOS || clock == null) {
            throw new IllegalArgumentException("Configuração de assinatura de imagem inválida.");
        }
    }

    public String url(String chaveObjeto, Long empresaId, Long produtoId) {
        LinkAssinado link = urlAssinado(chaveObjeto, empresaId, produtoId);
        return link == null ? null : link.url();
    }

    public LinkAssinado urlAssinado(String chaveObjeto, Long empresaId, Long produtoId) {
        if (!caminhoDoProduto(chaveObjeto, empresaId, produtoId)) return null;
        long expiraEm = clock.instant().plusSeconds(validadeSegundos).getEpochSecond();
        String assinatura = assinar(chaveObjeto, empresaId, produtoId, expiraEm);
        String url = baseUrl + "/imagens/produtos/" + empresaId + "/" + produtoId
                + "?expires=" + expiraEm + "&signature=" + assinatura;
        return new LinkAssinado(url, Instant.ofEpochSecond(expiraEm));
    }

    public LinkAssinado urlGaleria(UUID imagemId, String chaveObjeto, Long empresaId, Long produtoId) {
        if (imagemId == null || !caminhoDoProduto(chaveObjeto, empresaId, produtoId)) return null;
        long expiraEm = clock.instant().plusSeconds(validadeSegundos).getEpochSecond();
        String assinatura = assinarGaleria(imagemId, chaveObjeto, empresaId, produtoId, expiraEm);
        String url = baseUrl + "/imagens/produtos/galeria/" + imagemId
                + "?expires=" + expiraEm + "&signature=" + assinatura;
        return new LinkAssinado(url, Instant.ofEpochSecond(expiraEm));
    }

    public boolean validar(String chaveObjeto, Long empresaId, Long produtoId, long expiraEm, String assinatura) {
        if (!caminhoDoProduto(chaveObjeto, empresaId, produtoId)
                || assinatura == null || !validadeAceita(expiraEm)) return false;
        try {
            byte[] recebida = Base64.getUrlDecoder().decode(assinatura);
            byte[] esperada = Base64.getUrlDecoder().decode(assinar(chaveObjeto, empresaId, produtoId, expiraEm));
            return MessageDigest.isEqual(recebida, esperada);
        } catch (IllegalArgumentException erro) {
            return false;
        }
    }

    public boolean validarGaleria(UUID imagemId, String chaveObjeto, Long empresaId, Long produtoId,
                                  long expiraEm, String assinatura) {
        if (imagemId == null || !caminhoDoProduto(chaveObjeto, empresaId, produtoId) || assinatura == null
                || !validadeAceita(expiraEm)) return false;
        try {
            byte[] recebida = Base64.getUrlDecoder().decode(assinatura);
            byte[] esperada = Base64.getUrlDecoder().decode(
                    assinarGaleria(imagemId, chaveObjeto, empresaId, produtoId, expiraEm));
            return MessageDigest.isEqual(recebida, esperada);
        } catch (IllegalArgumentException erro) {
            return false;
        }
    }

    /** Retorna segundos inteiros que podem ser armazenados sem ultrapassar a expiração assinada. */
    public long cachePrivadoMaxAge(long expiraEm) {
        long restante = Duration.between(clock.instant(), Instant.ofEpochSecond(expiraEm)).getSeconds();
        return restante <= 0 ? 0 : Math.min(CACHE_MAXIMO_SEGUNDOS, restante);
    }

    private boolean validadeAceita(long expiraEm) {
        long agora = clock.instant().getEpochSecond();
        return expiraEm > agora && expiraEm - agora <= VALIDADE_MAXIMA_SEGUNDOS;
    }

    private boolean caminhoDoProduto(String chaveObjeto, Long empresaId, Long produtoId) {
        if (chaveObjeto == null || empresaId == null || produtoId == null
                || !chaveObjeto.startsWith(PREFIXO_OCI)) return false;
        Matcher matcher = CAMINHO_PRODUTO.matcher(chaveObjeto);
        return matcher.matches() && matcher.group(1).equals(empresaId.toString())
                && matcher.group(2).equals(produtoId.toString());
    }

    private String assinar(String chaveObjeto, Long empresaId, Long produtoId, long expiraEm) {
        return assinarPayload(empresaId + "\n" + produtoId + "\n" + expiraEm + "\n" + chaveObjeto);
    }

    private String assinarGaleria(UUID imagemId, String chaveObjeto, Long empresaId, Long produtoId,
                                  long expiraEm) {
        return assinarPayload(empresaId + "\n" + produtoId + "\n" + imagemId + "\n"
                + expiraEm + "\n" + chaveObjeto);
    }

    private String assinarPayload(String payload) {
        try {
            Mac mac = Mac.getInstance("HmacSHA256");
            mac.init(new SecretKeySpec(chave, "HmacSHA256"));
            return Base64.getUrlEncoder().withoutPadding()
                    .encodeToString(mac.doFinal(payload.getBytes(StandardCharsets.UTF_8)));
        } catch (java.security.GeneralSecurityException erro) {
            throw new IllegalStateException("Não foi possível assinar o acesso à imagem.", erro);
        }
    }
}
