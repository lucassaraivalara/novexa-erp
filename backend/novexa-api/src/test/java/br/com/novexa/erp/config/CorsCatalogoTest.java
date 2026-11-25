package br.com.novexa.erp.config;

import org.junit.jupiter.api.Test;
import org.springframework.http.HttpHeaders;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;
import org.springframework.web.cors.DefaultCorsProcessor;
import org.springframework.web.cors.UrlBasedCorsConfigurationSource;
import org.springframework.web.servlet.config.annotation.CorsRegistry;

import static org.assertj.core.api.Assertions.assertThat;

class CorsCatalogoTest {
    private static final String ORIGEM = "https://loja.example";
    private static final String CAMINHO = "/v1/public/lojas/loja-teste/catalogo";

    private static class Registro extends CorsRegistry {
        UrlBasedCorsConfigurationSource fonte() {
            var fonte = new UrlBasedCorsConfigurationSource();
            getCorsConfigurations().forEach(fonte::registerCorsConfiguration);
            return fonte;
        }
    }

    private MockHttpServletResponse processar(String metodo, String origem, String caminho, String cabecalhos) throws Exception {
        var registro = new Registro();
        new CorsConfig(ORIGEM).addCorsMappings(registro);
        var request = new MockHttpServletRequest(metodo, caminho);
        request.setServletPath(caminho);
        request.addHeader(HttpHeaders.ORIGIN, origem);
        if (cabecalhos != null) {
            request.addHeader(HttpHeaders.ACCESS_CONTROL_REQUEST_METHOD, "GET");
            request.addHeader(HttpHeaders.ACCESS_CONTROL_REQUEST_HEADERS, cabecalhos);
        }
        var response = new MockHttpServletResponse();
        new DefaultCorsProcessor().processRequest(registro.fonte().getCorsConfiguration(request), request, response);
        return response;
    }

    @Test
    void permiteRevalidacaoCondicionalNaOrigemConfigurada() throws Exception {
        var preflight = processar("OPTIONS", ORIGEM, CAMINHO, "if-none-match");
        assertThat(preflight.getStatus()).isEqualTo(200);
        assertThat(preflight.getHeader(HttpHeaders.ACCESS_CONTROL_ALLOW_HEADERS)).containsIgnoringCase("if-none-match");
        var resposta = processar("GET", ORIGEM, CAMINHO, null);
        assertThat(resposta.getHeader(HttpHeaders.ACCESS_CONTROL_EXPOSE_HEADERS)).containsIgnoringCase("etag");
    }

    @Test
    void naoAmpliaOrigensOuExpoeEtagEmOutrasRotas() throws Exception {
        assertThat(processar("OPTIONS", "https://outra.example", CAMINHO, "if-none-match").getStatus()).isEqualTo(403);
        assertThat(processar("GET", ORIGEM, "/produtos", null).getHeader(HttpHeaders.ACCESS_CONTROL_EXPOSE_HEADERS))
                .doesNotContain("ETag");
    }
}
