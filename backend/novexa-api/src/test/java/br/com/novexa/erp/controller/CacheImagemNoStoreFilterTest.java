package br.com.novexa.erp.controller;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;

import static org.assertj.core.api.Assertions.assertThat;

class CacheImagemNoStoreFilterTest {
    @Test
    void errosDeBytesEConsultaPublicaNaoSaoArmazenados() throws Exception {
        var filter = new CacheImagemNoStoreFilter();
        for (String path : new String[]{"/imagens/produtos/21/42", "/v1/public/lojas/abc/catalogo/produtos/ref/imagens"}) {
            var request = new MockHttpServletRequest("GET", path);
            var response = new MockHttpServletResponse();
            filter.doFilter(request, response, (req, res) ->
                    ((HttpServletResponse) res).setStatus(HttpServletResponse.SC_NOT_FOUND));
            assertThat(response.getStatus()).isEqualTo(404);
            assertThat(response.getHeader("Cache-Control")).isEqualTo("private, no-store, max-age=0");
        }
    }

    @Test
    void respostaDeSucessoPodeDefinirSuaPoliticaExplicita() throws Exception {
        var request = new MockHttpServletRequest("GET", "/imagens/produtos/21/42");
        var response = new MockHttpServletResponse();
        new CacheImagemNoStoreFilter().doFilter(request, response,
                (req, res) -> ((HttpServletResponse) res).setHeader("Cache-Control", "private, max-age=12"));

        assertThat(response.getHeader("Cache-Control")).isEqualTo("private, max-age=12");
    }
}
