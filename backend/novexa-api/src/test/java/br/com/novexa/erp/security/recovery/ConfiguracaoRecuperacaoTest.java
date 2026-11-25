package br.com.novexa.erp.security.recovery;

import org.junit.jupiter.api.Test;
import org.springframework.mock.env.MockEnvironment;
import static org.junit.jupiter.api.Assertions.*;

class ConfiguracaoRecuperacaoTest {
    @Test void desativadaNaoConsultaBancoNemEnvia() {
        var jdbc=org.mockito.Mockito.mock(org.springframework.jdbc.core.JdbcTemplate.class);
        var limite=org.mockito.Mockito.mock(LimiteRecuperacao.class);
        var entregas=org.mockito.Mockito.mock(org.springframework.beans.factory.ObjectProvider.class);
        var config=new ConfiguracaoRecuperacao(new MockEnvironment(),true,"http://localhost:5173/redefinir-senha");
        var service=new RecuperacaoSenhaService(config,entregas,jdbc,limite,null,null,new org.springframework.jdbc.datasource.DataSourceTransactionManager());
        try {
            assertThrows(org.springframework.web.server.ResponseStatusException.class,()->service.solicitar("123","a@example.test","ip"));
            assertThrows(org.springframework.web.server.ResponseStatusException.class,()->service.confirmar("token","senha","ip"));
            org.mockito.Mockito.verifyNoInteractions(jdbc,limite,entregas);
        } finally {service.encerrar();}
    }
    @Test void somenteLocalExplicitoPermiteRecuperacao() {
        for(String[] perfis : new String[][] { {}, {"prod"}, {"local","prod"}, {"default"} }) {
            var env=new MockEnvironment();env.setActiveProfiles(perfis);
            assertFalse(new ConfiguracaoRecuperacao(env,true,"http://localhost:5173/redefinir-senha").habilitada());
        }
        var env=new MockEnvironment();env.setActiveProfiles("local");
        assertFalse(new ConfiguracaoRecuperacao(env,false,"http://localhost:5173/redefinir-senha").habilitada());
        assertTrue(new ConfiguracaoRecuperacao(env,true,"http://localhost:5173/redefinir-senha").habilitada());
        assertThrows(IllegalStateException.class,()->new ConfiguracaoRecuperacao(env,true,"https://externo.example/redefinir"));
    }
}
