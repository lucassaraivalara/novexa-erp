package br.com.novexa.erp.storage;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.time.Instant;
import java.util.Base64;
import java.util.UUID;

@Component
public class ProdutoImagemLinkSigner {
    private static final String PREFIXO_OCI = "empresas/";
    private final byte[] chave;
    private final String baseUrl;
    private final long validadeSegundos;

    public record LinkAssinado(String url, Instant expiraEm) { }

    public ProdutoImagemLinkSigner(
            @Value("${novexa.jwt.secret}") String chave,
            @Value("${novexa.api.public-base-url}") String baseUrl,
            @Value("${novexa.images.url-ttl-seconds:900}") long validadeSegundos) {
        this.chave = chave.getBytes(StandardCharsets.UTF_8);
        this.baseUrl = baseUrl.replaceAll("/+$", "");
        this.validadeSegundos = validadeSegundos;
        if (this.chave.length < 32 || validadeSegundos < 60 || validadeSegundos > 86400) {
            throw new IllegalArgumentException("Configuração de assinatura de imagem inválida.");
        }
    }

    public String url(String chaveObjeto, Long empresaId, Long produtoId) {
        LinkAssinado link = urlAssinado(chaveObjeto, empresaId, produtoId);
        return link == null ? null : link.url();
    }

    public LinkAssinado urlAssinado(String chaveObjeto, Long empresaId, Long produtoId) {
        if (chaveObjeto == null || !chaveObjeto.startsWith(PREFIXO_OCI)) return null;
        long expiraEm = Instant.now().plusSeconds(validadeSegundos).getEpochSecond();
        String assinatura = assinar(chaveObjeto, empresaId, produtoId, expiraEm);
        String url = baseUrl + "/imagens/produtos/" + empresaId + "/" + produtoId
                + "?expires=" + expiraEm + "&signature=" + assinatura;
        return new LinkAssinado(url, Instant.ofEpochSecond(expiraEm));
    }

    public LinkAssinado urlGaleria(UUID imagemId, String chaveObjeto, Long empresaId, Long produtoId) {
        if (imagemId == null || chaveObjeto == null || !chaveObjeto.startsWith(PREFIXO_OCI)) return null;
        long expiraEm = Instant.now().plusSeconds(validadeSegundos).getEpochSecond();
        String assinatura = assinarGaleria(imagemId, chaveObjeto, empresaId, produtoId, expiraEm);
        String url = baseUrl + "/imagens/produtos/galeria/" + imagemId
                + "?expires=" + expiraEm + "&signature=" + assinatura;
        return new LinkAssinado(url, Instant.ofEpochSecond(expiraEm));
    }

    public boolean validar(String chaveObjeto, Long empresaId, Long produtoId, long expiraEm, String assinatura) {
        if (chaveObjeto == null || assinatura == null || expiraEm < Instant.now().getEpochSecond()
                || expiraEm > Instant.now().plusSeconds(validadeSegundos).getEpochSecond()) return false;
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
        if (imagemId == null || chaveObjeto == null || assinatura == null
                || expiraEm < Instant.now().getEpochSecond()
                || expiraEm > Instant.now().plusSeconds(validadeSegundos).getEpochSecond()) return false;
        try {
            byte[] recebida = Base64.getUrlDecoder().decode(assinatura);
            byte[] esperada = Base64.getUrlDecoder().decode(
                    assinarGaleria(imagemId, chaveObjeto, empresaId, produtoId, expiraEm));
            return MessageDigest.isEqual(recebida, esperada);
        } catch (IllegalArgumentException erro) {
            return false;
        }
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
