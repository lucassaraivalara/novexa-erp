package br.com.novexa.erp.security.recovery;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class LimiteRecuperacao {
    private final JdbcTemplate jdbc;
    private final CriptografiaRecuperacao cripto;
    @org.springframework.beans.factory.annotation.Value("${novexa.recuperacao.limites.solicitacoes-cpf-hora:5}") private int porCpf = 5;
    @org.springframework.beans.factory.annotation.Value("${novexa.recuperacao.limites.solicitacoes-ip-hora:20}") private int porIp = 20;
    @org.springframework.beans.factory.annotation.Value("${novexa.recuperacao.limites.intervalo-segundos:60}") private int intervalo = 60;
    @org.springframework.beans.factory.annotation.Value("${novexa.recuperacao.limites.confirmacoes-ip-minuto:10}") private int confirmacoesIp = 10;
    @org.springframework.beans.factory.annotation.Value("${novexa.recuperacao.limites.confirmacoes-token:5}") private int confirmacoesToken = 5;
    public LimiteRecuperacao(JdbcTemplate jdbc, CriptografiaRecuperacao cripto) { this.jdbc = jdbc; this.cripto = cripto; }
    @jakarta.annotation.PostConstruct void validarConfiguracao() {
        if (porCpf < 1 || porIp < 1 || intervalo < 1 || confirmacoesIp < 1 || confirmacoesToken < 1)
            throw new IllegalStateException("Os limites de recuperação devem ser positivos.");
    }
    @Transactional
    public boolean aceitar(String ip, String identificador, boolean confirmacao) {
        // Serializa a manutenção/capacidade dos contadores, não os usuários da empresa.
        jdbc.execute("SELECT pg_advisory_xact_lock(7064081)");
        // Manutenção termina nesta transação antes de qualquer lock de usuário/token da operação.
        jdbc.update("DELETE FROM recuperacao_senha WHERE hash_token IN (SELECT hash_token FROM recuperacao_senha WHERE expira_em < CURRENT_TIMESTAMP - interval '1 day' LIMIT 100)");
        jdbc.update("DELETE FROM recuperacao_limite WHERE chave IN (SELECT chave FROM recuperacao_limite WHERE expira_em < CURRENT_TIMESTAMP LIMIT 100)");
        if (jdbc.queryForObject("SELECT count(*) FROM recuperacao_limite", Integer.class) >= 10000) return false;
        boolean origem = contar((confirmacao ? "confirmar-ip:" : "solicitar-ip:") + ip, confirmacao ? confirmacoesIp : porIp, confirmacao ? 60 : 3600, 0);
        boolean identidade = contar((confirmacao ? "confirmar-token:" : "solicitar-cpf:") + identificador, confirmacao ? confirmacoesToken : porCpf, confirmacao ? 1800 : 3600, confirmacao ? 0 : intervalo);
        return origem && identidade;
    }
    private boolean contar(String chave, int maximo, int janela, int intervalo) {
        return !jdbc.queryForList("""
            INSERT INTO recuperacao_limite(chave,inicio,expira_em,proxima,quantidade)
            VALUES (?,CURRENT_TIMESTAMP,CURRENT_TIMESTAMP + (? * interval '1 second'),CURRENT_TIMESTAMP + (? * interval '1 second'),1)
            ON CONFLICT(chave) DO UPDATE SET
              inicio=CASE WHEN recuperacao_limite.expira_em <= CURRENT_TIMESTAMP THEN CURRENT_TIMESTAMP ELSE recuperacao_limite.inicio END,
              quantidade=CASE WHEN recuperacao_limite.expira_em <= CURRENT_TIMESTAMP THEN 1 ELSE recuperacao_limite.quantidade+1 END,
              expira_em=CASE WHEN recuperacao_limite.expira_em <= CURRENT_TIMESTAMP THEN CURRENT_TIMESTAMP + (? * interval '1 second') ELSE recuperacao_limite.expira_em END,
              proxima=CURRENT_TIMESTAMP + (? * interval '1 second')
            WHERE recuperacao_limite.proxima <= CURRENT_TIMESTAMP
              AND (recuperacao_limite.expira_em <= CURRENT_TIMESTAMP OR recuperacao_limite.quantidade < ?)
            RETURNING quantidade
            """, cripto.chave(chave), janela, intervalo, janela, intervalo, maximo).isEmpty();
    }
}
