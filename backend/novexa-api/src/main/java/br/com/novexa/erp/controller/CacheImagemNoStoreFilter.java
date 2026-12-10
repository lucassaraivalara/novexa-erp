package br.com.novexa.erp.controller;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.stereotype.Component;
import org.springframework.core.Ordered;
import org.springframework.core.annotation.Order;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;

/** Respostas de erro de imagem não podem herdar cache heurístico do cliente ou proxy. */
@Component
@Order(Ordered.HIGHEST_PRECEDENCE)
public class CacheImagemNoStoreFilter extends OncePerRequestFilter {
    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response,
                                    FilterChain filterChain) throws ServletException, IOException {
        String uri = request.getRequestURI().substring(request.getContextPath().length());
        boolean imagemOuCatalogo = uri.startsWith("/imagens/produtos/")
                || uri.matches("/v1/public/lojas/[^/]+/catalogo")
                || uri.matches("/v1/public/lojas/[^/]+/catalogo/produtos/[^/]+/imagens");
        filterChain.doFilter(request, response);
        if (imagemOuCatalogo && response.getStatus() >= 400) {
            response.setHeader("Cache-Control", "private, no-store, max-age=0");
        }
    }
}
