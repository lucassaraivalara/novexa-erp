package br.com.novexa.erp.security.recovery;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.util.HexFormat;
import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

@Component
public class CriptografiaRecuperacao {
    private final byte[] segredo;
    public CriptografiaRecuperacao(@Value("${novexa.jwt.secret}") String segredo) {
        this.segredo = segredo.getBytes(StandardCharsets.UTF_8);
    }
    public String chave(String texto) {
        try {
            var mac = Mac.getInstance("HmacSHA256");
            mac.init(new SecretKeySpec(segredo, "HmacSHA256"));
            return HexFormat.of().formatHex(mac.doFinal(("recuperacao:" + texto).getBytes(StandardCharsets.UTF_8)));
        } catch (java.security.GeneralSecurityException e) { throw new IllegalStateException("Falha criptográfica."); }
    }
    public static String hash(String texto) {
        try { return HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256").digest(texto.getBytes(StandardCharsets.UTF_8))); }
        catch (java.security.GeneralSecurityException e) { throw new IllegalStateException("Falha criptográfica."); }
    }
}
