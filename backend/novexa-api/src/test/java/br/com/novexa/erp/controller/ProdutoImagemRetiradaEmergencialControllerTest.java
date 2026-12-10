package br.com.novexa.erp.controller;

import br.com.novexa.erp.dto.ProdutoImagemRetiradaEmergencialRequestDTO;
import br.com.novexa.erp.entity.PerfilUsuario;
import br.com.novexa.erp.security.UsuarioAutenticado;
import br.com.novexa.erp.service.ProdutoImagemRetiradaEmergencialService;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpStatus;

import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class ProdutoImagemRetiradaEmergencialControllerTest {
    @Mock ProdutoImagemRetiradaEmergencialService retirada;
    @InjectMocks ProdutoImagemRetiradaEmergencialController controller;

    @Test
    void confirmaBloqueioQuandoOrigemEControladaPeloErp() {
        when(retirada.retirar(42L, imagemId(), "retirada urgente", usuario()))
                .thenReturn(ProdutoImagemRetiradaEmergencialService.Resultado.CONCLUIDA);

        var resposta = controller.retirar(42L, imagemId(), pedido(), usuario());

        assertThat(resposta.getStatusCode()).isEqualTo(HttpStatus.NO_CONTENT);
    }

    @Test
    void informaQueRetiradaNaOrigemSupabaseContinuaPendente() {
        when(retirada.retirar(42L, imagemId(), "retirada urgente", usuario()))
                .thenReturn(ProdutoImagemRetiradaEmergencialService.Resultado.ORIGEM_EXTERNA_PENDENTE);

        var resposta = controller.retirar(42L, imagemId(), pedido(), usuario());

        assertThat(resposta.getStatusCode()).isEqualTo(HttpStatus.ACCEPTED);
    }

    private ProdutoImagemRetiradaEmergencialRequestDTO pedido() {
        return new ProdutoImagemRetiradaEmergencialRequestDTO("retirada urgente");
    }

    private UUID imagemId() {
        return UUID.fromString("aaaaaaaa-aaaa-aaaa-aaaa-aaaaaaaaaaaa");
    }

    private UsuarioAutenticado usuario() {
        return new UsuarioAutenticado(9L, "synthetic", 21L, PerfilUsuario.ADMIN);
    }
}
