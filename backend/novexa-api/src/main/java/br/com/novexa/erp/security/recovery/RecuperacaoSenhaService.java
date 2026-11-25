package br.com.novexa.erp.security.recovery;

import br.com.novexa.erp.security.PoliticaSenha;
import jakarta.annotation.PreDestroy;
import java.security.SecureRandom;
import java.util.Base64;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.concurrent.*;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.http.HttpStatus;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.support.TransactionTemplate;
import org.springframework.web.server.ResponseStatusException;

@Service
public class RecuperacaoSenhaService {
    public static final String MENSAGEM = "Se os dados corresponderem a uma conta elegível, enviaremos as instruções de recuperação.";
    private final ConfiguracaoRecuperacao config;
    private final ObjectProvider<EntregaRecuperacao> entregas;
    private final JdbcTemplate jdbc;
    private final LimiteRecuperacao limite;
    private final CriptografiaRecuperacao cripto;
    private final PasswordEncoder encoder;
    private final TransactionTemplate tx;
    private final SecureRandom random = new SecureRandom();
    private final ThreadPoolExecutor fila = new ThreadPoolExecutor(1, 1, 0, TimeUnit.SECONDS,
            new ArrayBlockingQueue<>(32), r -> { var t = new Thread(r, "recuperacao-local"); t.setDaemon(true); return t; });

    public RecuperacaoSenhaService(ConfiguracaoRecuperacao config, ObjectProvider<EntregaRecuperacao> entregas,
            JdbcTemplate jdbc, LimiteRecuperacao limite, CriptografiaRecuperacao cripto,
            PasswordEncoder encoder, PlatformTransactionManager manager) {
        this.config = config; this.entregas = entregas; this.jdbc = jdbc; this.limite = limite;
        this.cripto = cripto; this.encoder = encoder; this.tx = new TransactionTemplate(manager);
    }
    public boolean habilitada() { return config.habilitada() && entregas.getIfAvailable() != null; }
    private void exigirHabilitada() {
        if (!habilitada()) throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Recuperação pública indisponível.");
    }
    public void solicitar(String cpf, String email, String ip) {
        exigirHabilitada();
        String documento = cpf.replaceAll("\\D", "");
        String endereco = email.trim().toLowerCase(Locale.ROOT);
        if (!limite.aceitar(ip, documento, false)) return;
        // A identidade e o envio são resolvidos após a resposta, inclusive para pares inexistentes.
        try { fila.execute(() -> {
            try {
                String token = tx.execute(status -> emitir(documento, endereco));
                if (token != null) entregas.getObject().enviar(endereco, config.url() + "#token=" + token);
            } catch (RuntimeException e) {
                org.slf4j.LoggerFactory.getLogger(getClass()).warn("Recuperação local não concluída; solicite novamente respeitando o intervalo.");
            }
        }); } catch (RejectedExecutionException e) { /* Capacidade limitada; resposta pública permanece genérica. */ }
    }
    private String emitir(String cpf, String email) {
        List<Map<String,Object>> candidatos = jdbc.queryForList("""
            SELECT u.id, u.empresa_id FROM usuario u JOIN empresas e ON e.id=u.empresa_id
            WHERE regexp_replace(u.cpf, '\\D', '', 'g')=? AND lower(trim(u.email))=?
            AND u.ativo IS DISTINCT FROM FALSE AND e.ativo IS DISTINCT FROM FALSE LIMIT 2
            """, cpf, email);
        if (candidatos.size() != 1 || email.isBlank()) return null;
        long id = ((Number)candidatos.getFirst().get("id")).longValue();
        var usuarios = usuarioComLock(id);
        if (usuarios.size() != 1) return null;
        var u = usuarios.getFirst();
        if (!email.equals(normalizarEmail(u.get("email"))) || !cpf.equals(String.valueOf(u.get("cpf")).replaceAll("\\D", ""))) return null;
        byte[] bytes = new byte[32]; random.nextBytes(bytes);
        String token = Base64.getUrlEncoder().withoutPadding().encodeToString(bytes);
        jdbc.update("UPDATE recuperacao_senha SET encerrado_em=CURRENT_TIMESTAMP WHERE usuario_id=? AND encerrado_em IS NULL", id);
        jdbc.update("""
            INSERT INTO recuperacao_senha(hash_token,usuario_id,empresa_id,versao_token,hash_email,expira_em)
            VALUES (?,?,?,?,?,CURRENT_TIMESTAMP + interval '30 minutes')
            """, CriptografiaRecuperacao.hash(token), id, u.get("empresa_id"), u.get("versao_token"), cripto.chave("email:"+email));
        return token;
    }
    public void confirmar(String token, String senha, String ip) {
        exigirHabilitada();
        if (!limite.aceitar(ip, token, true)) throw new ResponseStatusException(HttpStatus.TOO_MANY_REQUESTS, "Aguarde antes de tentar novamente.");
        PoliticaSenha.validar(senha);
        String hash = CriptografiaRecuperacao.hash(token);
        String nova = encoder.encode(senha);
        Boolean confirmado = tx.execute(status -> {
            var ids = jdbc.queryForList("SELECT usuario_id FROM recuperacao_senha WHERE hash_token=?", Long.class, hash);
            if (ids.size() != 1) return false;
            var usuarios = usuarioComLock(ids.getFirst());
            if (usuarios.size() != 1) return false;
            var u = usuarios.getFirst();
            var tokens = jdbc.queryForList("""
                SELECT versao_token,hash_email,empresa_id FROM recuperacao_senha
                WHERE hash_token=? AND encerrado_em IS NULL AND expira_em > CURRENT_TIMESTAMP FOR UPDATE
                """, hash);
            if (tokens.size() != 1) return false;
            var t = tokens.getFirst();
            if (!u.get("versao_token").equals(t.get("versao_token")) || !u.get("empresa_id").equals(t.get("empresa_id"))
                    || !cripto.chave("email:"+normalizarEmail(u.get("email"))).equals(t.get("hash_email"))) return false;
            jdbc.update("UPDATE usuario SET senha=?,versao_token=versao_token+1 WHERE id=?", nova, ids.getFirst());
            jdbc.update("UPDATE recuperacao_senha SET encerrado_em=CURRENT_TIMESTAMP WHERE usuario_id=? AND encerrado_em IS NULL", ids.getFirst());
            return true;
        });
        if (!Boolean.TRUE.equals(confirmado)) throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Link inválido ou expirado. Solicite um novo link.");
    }
    private List<Map<String,Object>> usuarioComLock(long id) {
        return jdbc.queryForList("""
            SELECT u.id,u.cpf,u.email,u.empresa_id,u.versao_token FROM usuario u JOIN empresas e ON e.id=u.empresa_id
            WHERE u.id=? AND u.ativo IS DISTINCT FROM FALSE AND e.ativo IS DISTINCT FROM FALSE FOR UPDATE OF u
            """, id);
    }
    private String normalizarEmail(Object email) { return email == null ? "" : email.toString().trim().toLowerCase(Locale.ROOT); }
    @PreDestroy public void encerrar() { fila.shutdownNow(); }
}
