package br.com.novexa.erp.security.recovery;

import br.com.novexa.erp.entity.*;
import br.com.novexa.erp.repository.*;
import br.com.novexa.erp.service.*;
import br.com.novexa.erp.security.PoliticaSenha;
import org.junit.jupiter.api.*;
import org.junit.jupiter.api.condition.EnabledIfSystemProperty;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.client.TestRestTemplate;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.context.*;
import org.springframework.http.*;
import java.util.*;
import java.util.concurrent.*;
import java.util.concurrent.atomic.AtomicInteger;
import static org.junit.jupiter.api.Assertions.*;

@EnabledIfSystemProperty(named="novexa.test.recovery.url", matches="jdbc:postgresql://127\\.0\\.0\\.1:55439/recovery_lab")
@ActiveProfiles("local")
@SpringBootTest(webEnvironment=SpringBootTest.WebEnvironment.RANDOM_PORT, properties={
    "novexa.jwt.secret=012345678901234567890123456789012345", "novexa.jwt.expiration-ms=60000",
    "novexa.recuperacao.habilitada=true", "novexa.recuperacao.caixa-chave=synthetic-mailbox-key-only-for-local-tests",
    "novexa.recuperacao.caixa-porta=0", "spring.jpa.show-sql=false", "spring.config.import=",
    "supabase.url=http://127.0.0.1:9", "supabase.secret-key=synthetic", "supabase.bucket=local"})
class RecuperacaoSenhaPostgresTest {
    static final String SCHEMA="recovery_"+UUID.randomUUID().toString().replace("-", "");
    static final String SENHA="Minha nova senha 123!";
    static final AtomicInteger SEQ=new AtomicInteger(100);
    @DynamicPropertySource static void banco(DynamicPropertyRegistry p) {
        p.add("spring.datasource.url", () -> System.getProperty("novexa.test.recovery.url")+"?currentSchema="+SCHEMA);
        p.add("spring.datasource.username", () -> "recovery_test"); p.add("spring.datasource.password", () -> "");
        p.add("spring.datasource.driver-class-name", () -> "org.postgresql.Driver");
        p.add("spring.jpa.hibernate.ddl-auto", () -> "validate"); p.add("spring.flyway.enabled", () -> "true");
        p.add("spring.flyway.schemas", () -> SCHEMA); p.add("spring.flyway.default-schema", () -> SCHEMA);
    }
    @Autowired JdbcTemplate jdbc;
    @Autowired EmpresaRepository empresas;
    @Autowired UsuarioRepository usuarios;
    @Autowired UsuarioService usuariosService;
    @Autowired RecuperacaoSenhaService service;
    @Autowired LimiteRecuperacao limite;
    @Autowired CriptografiaRecuperacao cripto;
    @Autowired CaixaEmailLocal caixa;
    @Autowired JwtService jwt;
    @Autowired PasswordEncoder encoder;
    @Autowired org.springframework.transaction.PlatformTransactionManager manager;
    @Autowired TestRestTemplate http;
    @LocalServerPort int port;
    UsuarioEntity usuario;
    @BeforeEach void preparar() {
        jdbc.update("DELETE FROM recuperacao_limite");
        usuario=novoUsuario("teste-"+UUID.randomUUID()+"@example.test");
    }
    UsuarioEntity novoUsuario(String email) {
        var empresa=new EmpresaEntity(); empresa.setRazaoSocial("Empresa sintética");empresa.setAtivo(true);
        empresa.setCnpj("TEST-"+SEQ.incrementAndGet());empresa=empresas.saveAndFlush(empresa);
        var u=new UsuarioEntity();u.setEmpresa(empresa);u.setAtivo(true);u.setNomeUsuario("Usuário sintético");u.setPerfil(PerfilUsuario.ADMIN);
        u.setCpf(cpf());u.setEmail(email);u.setSenha(encoder.encode("123"));return usuarios.saveAndFlush(u);
    }
    String cpf() {
        String s=String.valueOf(100000000+SEQ.incrementAndGet());
        for(int etapa=0;etapa<2;etapa++){int soma=0;for(int i=0;i<s.length();i++)soma+=(s.charAt(i)-'0')*(s.length()+1-i);int d=11-soma%11;s+=d>=10?"0":d;}
        return s;
    }
    ResponseEntity<String> solicitar(String cpf,String email) {
        return http.postForEntity("/auth/recuperacao/solicitar",Map.of("cpf",cpf,"email",email),String.class);
    }
    String emitir(UsuarioEntity u) throws Exception {
        var resposta=solicitar(u.getCpf(),u.getEmail());assertEquals(202,resposta.getStatusCode().value());
        for(int i=0;i<100;i++) {
            var mensagens=caixa.listar().stream().filter(m->m.destinatario().equals(u.getEmail())).toList();
            var hashes=jdbc.queryForList("SELECT hash_token FROM recuperacao_senha WHERE usuario_id=? AND encerrado_em IS NULL",String.class,u.getId());
            for(var m:mensagens) {
                String token=m.link().split("#token=")[1];
                if(hashes.contains(CriptografiaRecuperacao.hash(token))) return token;
            }
            Thread.sleep(25);
        }
        fail("Envio local não observado");return null;
    }
    ResponseEntity<String> confirmar(String token,String senha) {
        return http.postForEntity("/auth/recuperacao/confirmar",Map.of("token",token,"senha",senha),String.class);
    }
    long versao(UsuarioEntity u){return jdbc.queryForObject("SELECT versao_token FROM usuario WHERE id=?",Long.class,u.getId());}

    @Test void fluxoHttpRealHashBCryptLoginLegadoERevogacao() throws Exception {
        assertNotNull(usuariosService.autenticar(usuario.getCpf(),"123"));
        String antigo=jwt.gerarToken(usuario);String token=emitir(usuario);
        String hash=jdbc.queryForObject("SELECT hash_token FROM recuperacao_senha WHERE usuario_id=? AND encerrado_em IS NULL",String.class,usuario.getId());
        assertNotEquals(token,hash);assertEquals(CriptografiaRecuperacao.hash(token),hash);
        assertEquals(1800,jdbc.queryForObject("SELECT extract(epoch from expira_em-criado_em)::int FROM recuperacao_senha WHERE hash_token=?",Integer.class,hash));
        assertEquals(200,confirmar(token,SENHA).getStatusCode().value());
        assertNotNull(usuariosService.autenticar(usuario.getCpf(),SENHA));assertEquals(1,versao(usuario));
        var headers=new HttpHeaders();headers.setBearerAuth(antigo);
        assertEquals(401,http.exchange("/usuarios/pagina",HttpMethod.GET,new HttpEntity<>(headers),String.class).getStatusCode().value());
        assertEquals(400,confirmar(token,SENHA+"x").getStatusCode().value());assertEquals(1,versao(usuario));
    }
    @Test void identidadeIsoladaRespostaGenericaEHeadersForjados() throws Exception {
        var outro=novoUsuario(usuario.getEmail());
        var ausente=solicitar(usuario.getCpf(),"incorreto@example.test");
        // Usa outro CPF para não acionar cooldown do primeiro pedido.
        var elegivel=solicitar(outro.getCpf(),outro.getEmail());
        assertEquals(ausente.getStatusCode(),elegivel.getStatusCode());assertEquals(ausente.getBody(),elegivel.getBody());
        Thread.sleep(150);assertEquals(0,jdbc.queryForObject("SELECT count(*) FROM recuperacao_senha WHERE usuario_id=?",Integer.class,usuario.getId()));
        jdbc.update("UPDATE recuperacao_limite SET proxima=CURRENT_TIMESTAMP-interval '1 second'");
        String token=emitir(usuario);assertEquals(200,confirmar(token,SENHA).getStatusCode().value());assertEquals(0,versao(outro));
    }
    @Test void novaSolicitacaoRevogaAnteriorECooldownNaoRevoga() throws Exception {
        String token=emitir(usuario);solicitar(usuario.getCpf(),usuario.getEmail());Thread.sleep(100);
        assertEquals(1,jdbc.queryForObject("SELECT count(*) FROM recuperacao_senha WHERE usuario_id=?",Integer.class,usuario.getId()));
        jdbc.update("UPDATE recuperacao_limite SET proxima=CURRENT_TIMESTAMP-interval '1 second'");
        int anterior=caixa.listar().size();solicitar(usuario.getCpf(),usuario.getEmail());
        for(int i=0;i<100&&caixa.listar().size()==anterior;i++)Thread.sleep(25);
        assertEquals(400,confirmar(token,SENHA).getStatusCode().value());
        var novo=caixa.listar().stream().filter(m->m.destinatario().equals(usuario.getEmail())).toList().getLast().link().split("#token=")[1];
        assertNotEquals(token,novo);assertEquals(200,confirmar(novo,SENHA).getStatusCode().value());
    }
    @Test void tokenExpiradoEmailAlteradoEContaInativaNaoRecuperam() throws Exception {
        String token=emitir(usuario);
        jdbc.update("UPDATE recuperacao_senha SET criado_em=CURRENT_TIMESTAMP-interval '2 hours',expira_em=CURRENT_TIMESTAMP-interval '1 hour' WHERE usuario_id=?",usuario.getId());
        assertEquals(400,confirmar(token,SENHA).getStatusCode().value());assertEquals(0,versao(usuario));
        jdbc.update("UPDATE recuperacao_limite SET proxima=CURRENT_TIMESTAMP-interval '1 second'");
        int anterior=caixa.listar().size();solicitar(usuario.getCpf(),usuario.getEmail());for(int i=0;i<100&&caixa.listar().size()==anterior;i++)Thread.sleep(25);
        String novo=caixa.listar().stream().filter(m->m.destinatario().equals(usuario.getEmail())).toList().getLast().link().split("#token=")[1];
        jdbc.update("UPDATE usuario SET email=? WHERE id=?","alterado@example.test",usuario.getId());
        assertEquals(400,confirmar(novo,SENHA).getStatusCode().value());assertEquals(0,versao(usuario));
        jdbc.update("UPDATE usuario SET ativo=false WHERE id=?",usuario.getId());
        assertEquals(400,confirmar(novo,SENHA).getStatusCode().value());
    }
    @Test void reativarEmpresaOuRestaurarEmailNaoRessuscitaToken() throws Exception {
        String token=emitir(usuario);
        jdbc.update("UPDATE empresas SET ativo=false WHERE id=?",usuario.getEmpresa().getId());
        jdbc.update("UPDATE empresas SET ativo=true WHERE id=?",usuario.getEmpresa().getId());
        assertEquals(400,confirmar(token,SENHA).getStatusCode().value());
        jdbc.update("UPDATE recuperacao_limite SET proxima=CURRENT_TIMESTAMP-interval '1 second'");
        int anterior=caixa.listar().size();solicitar(usuario.getCpf(),usuario.getEmail());for(int i=0;i<100&&caixa.listar().size()==anterior;i++)Thread.sleep(25);
        String novo=caixa.listar().stream().filter(m->m.destinatario().equals(usuario.getEmail())).toList().getLast().link().split("#token=")[1];
        jdbc.update("UPDATE usuario SET email='alterado@example.test' WHERE id=?",usuario.getId());
        jdbc.update("UPDATE usuario SET email=? WHERE id=?",usuario.getEmail(),usuario.getId());
        assertEquals(400,confirmar(novo,SENHA).getStatusCode().value());assertEquals(0,versao(usuario));
    }
    @Test void senhaInvalidaNaoConsomeEPoliticaCompartilhada() throws Exception {
        String token=emitir(usuario);
        assertEquals(400,confirmar(token,"123").getStatusCode().value());
        assertEquals(200,confirmar(token,SENHA).getStatusCode().value());
        assertThrows(RuntimeException.class,()->usuariosService.redefinirSenha(usuario.getId(),"curta",usuario.getEmpresa().getId()));
        assertThrows(RuntimeException.class,()->PoliticaSenha.validar("😀".repeat(19)));
        assertThrows(RuntimeException.class,()->PoliticaSenha.validar("a".repeat(14)));
        assertDoesNotThrow(()->PoliticaSenha.validar("😀".repeat(15)));
        assertDoesNotThrow(()->PoliticaSenha.validar("a".repeat(72)));
    }
    @Test void consumoConcorrenteSomenteUmaTroca() throws Exception {
        String token=emitir(usuario);var pool=Executors.newFixedThreadPool(2);var inicio=new CountDownLatch(1);
        try {
            Callable<Integer> confirmar=()->{inicio.await();return confirmar(token,SENHA).getStatusCode().value();};
            var a=pool.submit(confirmar);var b=pool.submit(confirmar);inicio.countDown();
            var status=new ArrayList<>(List.of(a.get(10,TimeUnit.SECONDS),b.get(10,TimeUnit.SECONDS)));Collections.sort(status);
            assertEquals(List.of(200,400),status);assertEquals(1,versao(usuario));
        } finally {pool.shutdownNow();}
    }
    @Test void falhaRealDeBancoReverteSenhaEToken() throws Exception {
        String token=emitir(usuario);
        jdbc.execute("CREATE FUNCTION recovery_fail() RETURNS trigger LANGUAGE plpgsql AS $$ BEGIN RAISE EXCEPTION 'synthetic rollback'; END $$");
        jdbc.execute("CREATE TRIGGER recovery_fail BEFORE UPDATE ON recuperacao_senha FOR EACH ROW EXECUTE FUNCTION recovery_fail()");
        try { assertThrows(RuntimeException.class,()->service.confirmar(token,SENHA,"rollback-ip")); }
        finally {jdbc.execute("DROP TRIGGER recovery_fail ON recuperacao_senha");jdbc.execute("DROP FUNCTION recovery_fail()");}
        assertEquals(0,versao(usuario));assertNotNull(usuariosService.autenticar(usuario.getCpf(),"123"));
        assertEquals(200,confirmar(token,SENHA).getStatusCode().value());
    }
    @Test void limitesPersistemENaoDependemDaExistenciaDoUsuario() {
        assertTrue(limite.aceitar("ip-sintetico","cpf-inexistente",false));
        assertFalse(new LimiteRecuperacao(jdbc,cripto).aceitar("ip-sintetico","cpf-inexistente",false));
        assertTrue(jdbc.queryForList("SELECT chave FROM recuperacao_limite",String.class).stream().allMatch(s->s.matches("[a-f0-9]{64}")));
    }
    @Test void caixaLocalNaoExpostaNaApiNemSemChave() {
        assertEquals(401,http.getForEntity("/mensagens",String.class).getStatusCode().value());
        var local=new org.springframework.web.client.RestTemplate();
        assertThrows(org.springframework.web.client.HttpClientErrorException.class,()->local.getForObject("http://127.0.0.1:"+caixa.porta()+"/mensagens",String.class));
        var h=new HttpHeaders();h.set("X-Local-Mailbox-Key","synthetic-mailbox-key-only-for-local-tests");
        assertEquals(200,local.exchange("http://127.0.0.1:"+caixa.porta()+"/mensagens",HttpMethod.GET,new HttpEntity<>(h),String.class).getStatusCode().value());
    }
    @Test void emissaoConcorrenteMantemSomenteUmTokenAtivo() throws Exception {
        var pool=Executors.newFixedThreadPool(2);var inicio=new CountDownLatch(1);
        try {
            Callable<Integer> pedido=()->{inicio.await();return solicitar(usuario.getCpf(),usuario.getEmail()).getStatusCode().value();};
            var a=pool.submit(pedido);var b=pool.submit(pedido);inicio.countDown();assertEquals(202,a.get());assertEquals(202,b.get());
            for(int i=0;i<100&&jdbc.queryForObject("SELECT count(*) FROM recuperacao_senha WHERE usuario_id=?",Integer.class,usuario.getId())==0;i++)Thread.sleep(25);
            assertEquals(1,jdbc.queryForObject("SELECT count(*) FROM recuperacao_senha WHERE usuario_id=? AND encerrado_em IS NULL",Integer.class,usuario.getId()));
        } finally {pool.shutdownNow();}
    }
    @Test void cadastroPoliticaERecuperacaoAdministrativaSemEmail() {
        usuario.setEmail(null);usuarios.saveAndFlush(usuario);
        usuariosService.redefinirSenha(usuario.getId(),SENHA,usuario.getEmpresa().getId());
        assertNotNull(usuariosService.autenticar(usuario.getCpf(),SENHA));
        var novo=new UsuarioEntity();novo.setCpf(cpf());novo.setNomeUsuario("Cadastro sintético");novo.setSenha("123");
        assertThrows(RuntimeException.class,()->usuariosService.salvar(novo,usuario.getEmpresa().getId()));
        novo.setSenha(SENHA);assertNotNull(usuariosService.salvar(novo,usuario.getEmpresa().getId()).getId());
    }
    @Test void usuarioOuEmpresaInativosNaoRecebemLink() throws Exception {
        jdbc.update("UPDATE empresas SET ativo=false WHERE id=?",usuario.getEmpresa().getId());
        solicitar(usuario.getCpf(),usuario.getEmail());Thread.sleep(150);
        assertTrue(caixa.listar().stream().noneMatch(m->m.destinatario().equals(usuario.getEmail())));
        assertEquals(0,jdbc.queryForObject("SELECT count(*) FROM recuperacao_senha WHERE usuario_id=?",Integer.class,usuario.getId()));
    }
    @Test void prepararFixtureSinteticaParaNavegador() throws Exception {
        String arquivo=System.getProperty("novexa.test.recovery.fixture");
        if(arquivo!=null) {
            var conteudo=Map.of("schema",SCHEMA,"cpf",usuario.getCpf(),"email",usuario.getEmail());
            java.nio.file.Files.writeString(java.nio.file.Path.of(arquivo),new com.fasterxml.jackson.databind.ObjectMapper().writeValueAsString(conteudo));
        }
    }
    @Test void duplicidadeDefensivaNuncaSelecionaPrimeiroUsuario() throws Exception {
        var duplicado=novoUsuario(usuario.getEmail());String cpfAnterior=duplicado.getCpf();
        var sentinela=novoUsuario("sentinela-"+UUID.randomUUID()+"@example.test");
        jdbc.execute("DROP INDEX uk_usuario_cpf_normalizado");
        try {
            jdbc.update("UPDATE usuario SET cpf=? WHERE id=?",usuario.getCpf(),duplicado.getId());
            solicitar(usuario.getCpf(),usuario.getEmail());emitir(sentinela); // FIFO: aguarda a solicitação anterior.
            assertEquals(0,jdbc.queryForObject("SELECT count(*) FROM recuperacao_senha WHERE usuario_id IN (?,?)",Integer.class,usuario.getId(),duplicado.getId()));
        } finally {
            jdbc.update("UPDATE usuario SET cpf=? WHERE id=?",cpfAnterior,duplicado.getId());
            jdbc.execute("CREATE UNIQUE INDEX uk_usuario_cpf_normalizado ON usuario ((regexp_replace(cpf, '\\D', '', 'g'))) WHERE cpf IS NOT NULL AND regexp_replace(cpf, '\\D', '', 'g') <> ''");
        }
    }
    @Test void headersForjadosNaoContornamLimiteEClientePublicoIgnoraJwtAntigo() {
        for(int i=0;i<22;i++) {
            var headers=new HttpHeaders();headers.set("X-Forwarded-For","198.51.100."+i);headers.setBearerAuth("jwt-antigo-invalido");
            assertEquals(202,http.postForEntity("/auth/recuperacao/solicitar",new HttpEntity<>(Map.of("cpf","00000000000","email","ausente@example.test"),headers),String.class).getStatusCode().value());
        }
        assertEquals(20,jdbc.queryForObject("SELECT quantidade FROM recuperacao_limite WHERE chave=?",Integer.class,cripto.chave("solicitar-ip:127.0.0.1")));
        for(int i=0;i<10;i++) assertEquals(400,confirmar("invalido-"+i,SENHA).getStatusCode().value());
        assertEquals(429,confirmar("invalido-extra",SENHA).getStatusCode().value());
    }
    @Test void migracaoV63ParaV72PreservaDadosLegados() {
        String schema=SCHEMA+"_upgrade";
        String url=System.getProperty("novexa.test.recovery.url")+"?currentSchema="+schema;
        org.flywaydb.core.Flyway.configure().dataSource(url,"recovery_test","").schemas(schema).defaultSchema(schema).target("63").load().migrate();
        var local=new JdbcTemplate(new org.springframework.jdbc.datasource.DriverManagerDataSource(url,"recovery_test",""));
        long empresa=local.queryForObject("INSERT INTO empresas(razao_social,cnpj,ativo) VALUES ('Legada','LEGADO',true) RETURNING id",Long.class);
        local.update("INSERT INTO usuario(nome_usuario,cpf,email,senha,empresa_id,ativo,perfil) VALUES ('Legado','52998224725','legado@example.test','hash-legado-sintetico',?,true,'ADMIN')",empresa);
        var flyway=org.flywaydb.core.Flyway.configure().dataSource(url,"recovery_test","").schemas(schema).defaultSchema(schema).target("72").load();
        assertEquals(2,flyway.migrate().migrationsExecuted);flyway.validate();
        assertEquals("hash-legado-sintetico",local.queryForObject("SELECT senha FROM usuario",String.class));
        assertEquals("72",flyway.info().current().getVersion().toString());
    }
    @Test void falhaDeEntregaAposCommitNaoExpostaAoSolicitante() throws Exception {
        var chamada=new CountDownLatch(1);var persistido=new java.util.concurrent.atomic.AtomicBoolean();
        var beans=new org.springframework.beans.factory.support.DefaultListableBeanFactory();
        beans.registerSingleton("entrega",(EntregaRecuperacao)(email,link)->{
            persistido.set(jdbc.queryForObject("SELECT count(*) FROM recuperacao_senha WHERE usuario_id=?",Integer.class,usuario.getId())==1);
            chamada.countDown();throw new IllegalStateException("Falha sintética de entrega");
        });
        var env=new org.springframework.mock.env.MockEnvironment();env.setActiveProfiles("local");
        var isolado=new RecuperacaoSenhaService(new ConfiguracaoRecuperacao(env,true,"http://localhost:5173/redefinir-senha"),beans.getBeanProvider(EntregaRecuperacao.class),jdbc,limite,cripto,encoder,manager);
        try {assertDoesNotThrow(()->isolado.solicitar(usuario.getCpf(),usuario.getEmail(),"ip-entrega"));assertTrue(chamada.await(5,TimeUnit.SECONDS));assertTrue(persistido.get());}
        finally {isolado.encerrar();}
    }
    @Test void amostrasDeTempoComRespostaGenericaParaExistentesEInexistentes() throws Exception {
        var existentes=new ArrayList<Long>();var inexistentes=new ArrayList<Long>();
        for(int i=0;i<12;i++) {
            for(boolean existe:List.of(true,false)) {
                jdbc.update("DELETE FROM recuperacao_limite");
                long inicio=System.nanoTime();
                var resposta=solicitar(existe?usuario.getCpf():"00000000000",existe?usuario.getEmail():"ausente@example.test");
                long micros=(System.nanoTime()-inicio)/1000;
                assertEquals(202,resposta.getStatusCode().value());assertTrue(resposta.getBody().contains(RecuperacaoSenhaService.MENSAGEM));
                (existe?existentes:inexistentes).add(micros);
            }
        }
        String arquivo=System.getProperty("novexa.test.recovery.fixture");
        if(arquivo!=null) java.nio.file.Files.writeString(java.nio.file.Path.of(arquivo).resolveSibling("http-timing.json"),new com.fasterxml.jackson.databind.ObjectMapper().writeValueAsString(Map.of("unidade","microsegundos","existentes",existentes,"inexistentes",inexistentes,"nota","12 amostras locais por cenário; sem garantia estatística de tempo constante ou produção")));
    }
}
