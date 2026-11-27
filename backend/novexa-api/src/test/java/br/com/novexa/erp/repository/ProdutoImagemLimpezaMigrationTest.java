package br.com.novexa.erp.repository;

import org.junit.jupiter.api.Test;
import org.springframework.core.io.ClassPathResource;
import org.springframework.jdbc.datasource.init.ScriptUtils;

import java.sql.DriverManager;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class ProdutoImagemLimpezaMigrationTest {
    @Test
    void criaFilaDuravelComChaveUnicaEAtributosDeRetentativa() throws Exception {
        try (var conexao = DriverManager.getConnection(
                "jdbc:h2:mem:produto_imagem_limpeza;MODE=PostgreSQL;DB_CLOSE_DELAY=-1", "sa", "")) {
            ScriptUtils.executeSqlScript(conexao,
                    new ClassPathResource("db/migration/V80__cria_fila_limpeza_imagens_produto.sql"));
            String chave = "empresas/3/produtos/8/00000000-0000-0000-0000-000000000008.webp";
            try (var insert = conexao.prepareStatement("""
                    insert into produto_imagem_limpeza_pendente(empresa_id, produto_id, chave_objeto)
                    values (?, ?, ?)
                    """)) {
                insert.setLong(1, 3L);
                insert.setLong(2, 8L);
                insert.setString(3, chave);
                assertThat(insert.executeUpdate()).isEqualTo(1);
            }

            assertThatThrownBy(() -> {
                try (var insert = conexao.prepareStatement("""
                        insert into produto_imagem_limpeza_pendente(empresa_id, produto_id, chave_objeto)
                        values (3, 8, ?)
                        """)) {
                    insert.setString(1, chave);
                    insert.executeUpdate();
                }
            }).isInstanceOf(java.sql.SQLException.class);
        }
    }
}
