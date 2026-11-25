package br.com.novexa.erp.controller;

import br.com.novexa.erp.entity.*;
import br.com.novexa.erp.repository.*;
import br.com.novexa.erp.service.JwtService;
import br.com.novexa.erp.support.AutenticacaoTeste;
import com.fasterxml.jackson.databind.JsonNode;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.client.TestRestTemplate;
import org.springframework.http.*;
import java.math.BigDecimal;
import java.util.Map;
import java.util.List;
import static org.assertj.core.api.Assertions.assertThat;

/** HTTP real em porta aleatória; banco exclusivamente em memória, sem Flyway. */
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT, properties = {
        "spring.datasource.url=jdbc:h2:mem:loja-rede;MODE=PostgreSQL;DB_CLOSE_DELAY=-1",
        "spring.datasource.username=sa", "spring.datasource.password=",
        "spring.datasource.driver-class-name=org.h2.Driver", "spring.jpa.hibernate.ddl-auto=create-drop",
        "spring.flyway.enabled=false", "novexa.jwt.secret=01234567890123456789012345678901",
        "novexa.jwt.expiration-ms=600000"})
class LojaVirtualRedeTest {
    @Autowired TestRestTemplate http;
    @Autowired EmpresaRepository empresas;
    @Autowired ProdutoRepository produtos;
    @Autowired UsuarioRepository usuarios;
    @Autowired JwtService jwt;
    @Autowired com.fasterxml.jackson.databind.ObjectMapper json;

    @Test void fluxoAdministrativoPorRedeComTenantELoteParcial() throws Exception {
        var empresa = empresa();
        var outra = empresa();
        var token = AutenticacaoTeste.token(usuarios, jwt, empresa, PerfilUsuario.ADMIN, "12345678909");
        var tokenB = AutenticacaoTeste.token(usuarios, jwt, outra, PerfilUsuario.ADMIN, "52998224725");
        var produto = produto(empresa, ModalidadeVenda.INTEIRA);
        var fracionado = produto(empresa, ModalidadeVenda.FRACIONADA);
        var criada = chamar(HttpMethod.POST, "/lojas-virtuais", token, Map.of("nome", "Loja teste"), 201);
        long id = criada.path("id").asLong();
        String loja = "/lojas-virtuais/" + id;
        String base = loja + "/produtos";
        assertThat(chamar(HttpMethod.GET, "/lojas-virtuais", token, null, 200).path("totalItems").asInt()).isEqualTo(1);
        var editada = chamar(HttpMethod.PUT, loja, token, Map.of("nome", "Loja editada"), 200);
        assertThat(editada.path("publicId")).isEqualTo(criada.path("publicId"));
        assertThat(editada.path("nome").asText()).isEqualTo("Loja editada");
        chamar(HttpMethod.PATCH, loja + "/situacao", token, Map.of("ativo", false), 200);
        chamar(HttpMethod.PATCH, loja + "/situacao", token, Map.of("ativo", true), 200);
        assertThat(chamar(HttpMethod.GET, base, token, null, 200).path("totalItems").asInt()).isEqualTo(2);
        String individual = base + "/" + produto.getId() + "/publicacao";
        assertThat(chamar(HttpMethod.PUT, individual, token, Map.of("publicado", true), 200).path("sucesso").asBoolean()).isTrue();
        assertThat(chamar(HttpMethod.PUT, individual, token, Map.of("publicado", false), 200).path("publicado").asBoolean()).isFalse();
        var ids = List.of(produto.getId(), fracionado.getId());
        var lote = chamar(HttpMethod.PUT, base + "/publicacoes", token, Map.of("produtoIds", ids, "publicado", true), 200);
        assertThat(lote.get(0).path("sucesso").asBoolean()).isTrue();
        assertThat(lote.get(1).path("motivo").asText()).isEqualTo("MODALIDADE_VENDA_FRACIONADA");
        var despublicados = chamar(HttpMethod.PUT, base + "/publicacoes", token, Map.of("produtoIds", ids, "publicado", false), 200);
        assertThat(despublicados.get(0).path("publicado").asBoolean()).isFalse();
        assertThat(despublicados.get(1).path("sucesso").asBoolean()).isTrue();
        chamar(HttpMethod.GET, base, tokenB, null, 404);
        chamar(HttpMethod.PUT, individual, tokenB, Map.of("publicado", true), 404);
        chamar(HttpMethod.GET, base, null, null, 401);
        chamar(HttpMethod.POST, "/lojas-virtuais", token, Map.of("nome", ""), 400);
        assertThat(chamar(HttpMethod.GET, base, token, null, 200).path("items").get(0).path("publicado").asBoolean()).isFalse();
        assertThat(produtos.findById(produto.getId()).orElseThrow().getEstoqueAtual()).isEqualByComparingTo("2.500");
    }

    private JsonNode chamar(HttpMethod metodo, String caminho, String token, Object corpo, int status) throws Exception {
        var headers = new HttpHeaders();
        headers.setContentType(MediaType.APPLICATION_JSON);
        if (token != null) headers.set(HttpHeaders.AUTHORIZATION, token);
        var resposta = http.exchange(caminho, metodo, new HttpEntity<>(corpo, headers), String.class);
        assertThat(resposta.getStatusCode().value()).as("%s %s: %s", metodo, caminho, resposta.getBody()).isEqualTo(status);
        return status >= 400 ? json.createObjectNode() : json.readTree(resposta.getBody());
    }
    private EmpresaEntity empresa() {
        var e = new EmpresaEntity(); e.setRazaoSocial("Empresa sintética"); e.setAtivo(true);
        e.getCadastro().setRegimeTributario(RegimeTributario.SIMPLES_NACIONAL);
        return empresas.saveAndFlush(e);
    }
    private ProdutoEntity produto(EmpresaEntity empresa, ModalidadeVenda modalidade) {
        var p = new ProdutoEntity(); p.setEmpresa(empresa); p.setNome(modalidade.name());
        p.setUnidadeMedida("UN"); p.setModalidadeVenda(modalidade);
        p.setPrecoVenda(BigDecimal.TEN); p.setEstoqueAtual(new BigDecimal("2.500"));
        return produtos.saveAndFlush(p);
    }
}
