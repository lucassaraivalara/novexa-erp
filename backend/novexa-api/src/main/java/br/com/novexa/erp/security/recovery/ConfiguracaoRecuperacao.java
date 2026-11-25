package br.com.novexa.erp.security.recovery;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.env.Environment;
import org.springframework.stereotype.Component;
import java.net.URI;
import java.util.Arrays;

@Component
public class ConfiguracaoRecuperacao {
    private final boolean habilitada;
    private final String url;
    public ConfiguracaoRecuperacao(Environment ambiente,
            @Value("${novexa.recuperacao.habilitada:false}") boolean habilitada,
            @Value("${novexa.recuperacao.url-local:http://localhost:5173/redefinir-senha}") String url) {
        var perfis = Arrays.asList(ambiente.getActiveProfiles());
        this.habilitada = habilitada && perfis.contains("local") && !perfis.contains("prod");
        this.url = url;
        if (this.habilitada) {
            URI uri = URI.create(url);
            if (!"http".equals(uri.getScheme()) || !("localhost".equals(uri.getHost()) || "127.0.0.1".equals(uri.getHost()))
                    || uri.getRawQuery() != null || uri.getRawFragment() != null || uri.getUserInfo() != null)
                throw new IllegalStateException("A recuperação local exige URL HTTP de loopback sem parâmetros.");
        }
    }
    public boolean habilitada() { return habilitada; }
    public String url() { return url; }
}
