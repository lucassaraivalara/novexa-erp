package br.com.novexa.erp.security.recovery;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.sun.net.httpserver.HttpServer;
import jakarta.annotation.PreDestroy;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.time.Instant;
import java.util.ArrayDeque;
import java.util.List;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Component;

@Component
@Profile("local & !prod")
@ConditionalOnProperty(name="novexa.recuperacao.habilitada", havingValue="true")
public class CaixaEmailLocal implements EntregaRecuperacao {
    public record Mensagem(String destinatario, String link, Instant criadoEm) { }
    private final ArrayDeque<Mensagem> mensagens = new ArrayDeque<>();
    private final HttpServer servidor;
    public CaixaEmailLocal(ObjectMapper json,
            @Value("${novexa.recuperacao.caixa-chave:}") String chave,
            @Value("${novexa.recuperacao.caixa-porta:8026}") int porta) throws java.io.IOException {
        if (chave.length() < 32) throw new IllegalStateException("Configure uma chave local de caixa de e-mail com pelo menos 32 caracteres.");
        servidor = HttpServer.create(new InetSocketAddress("127.0.0.1", porta), 8);
        servidor.createContext("/mensagens", exchange -> {
            String recebida = exchange.getRequestHeaders().getFirst("X-Local-Mailbox-Key");
            boolean autorizado = recebida != null && MessageDigest.isEqual(chave.getBytes(StandardCharsets.UTF_8), recebida.getBytes(StandardCharsets.UTF_8));
            if (!autorizado || !"GET".equals(exchange.getRequestMethod()) || exchange.getRequestHeaders().containsKey("Origin")
                    || !"/mensagens".equals(exchange.getRequestURI().toString())) {
                exchange.sendResponseHeaders(403, -1); exchange.close(); return;
            }
            byte[] bytes = json.writeValueAsBytes(listar());
            exchange.getResponseHeaders().set("Content-Type", "application/json; charset=utf-8");
            exchange.getResponseHeaders().set("Cache-Control", "no-store");
            exchange.sendResponseHeaders(200, bytes.length);
            try (var out = exchange.getResponseBody()) { out.write(bytes); }
        });
        servidor.start();
    }
    @Override public synchronized void enviar(String destinatario, String link) {
        limpar(); if (mensagens.size() >= 100) mensagens.removeFirst();
        mensagens.addLast(new Mensagem(destinatario, link, Instant.now()));
    }
    public synchronized List<Mensagem> listar() { limpar(); return List.copyOf(mensagens); }
    private void limpar() { mensagens.removeIf(m -> m.criadoEm().isBefore(Instant.now().minusSeconds(1800))); }
    public int porta() { return servidor.getAddress().getPort(); }
    @PreDestroy public void encerrar() { servidor.stop(0); }
}
