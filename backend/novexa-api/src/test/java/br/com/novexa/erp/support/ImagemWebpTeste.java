package br.com.novexa.erp.support;

import java.util.Base64;

public final class ImagemWebpTeste {
    private static final byte[] WEBP = Base64.getDecoder()
            .decode("UklGRiIAAABXRUJQVlA4IBYAAAAwAQCdASoBAAEADsD+JaQAA3AAAAAA");

    private ImagemWebpTeste() { }

    public static byte[] bytes() {
        return WEBP.clone();
    }
}
