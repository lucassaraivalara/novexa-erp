package br.com.novexa.erp.controller;

import br.com.novexa.erp.dto.DevolucaoVendaResponseDTO;
import br.com.novexa.erp.dto.DevolucaoVendaRequestDTO;
import br.com.novexa.erp.dto.DevolucaoVendaElegibilidadeDTO;
import br.com.novexa.erp.dto.DevolucaoVendaResumoDTO;
import br.com.novexa.erp.dto.PaginaResponseDTO;
import br.com.novexa.erp.entity.PerfilUsuario;
import br.com.novexa.erp.security.UsuarioAutenticado;
import br.com.novexa.erp.service.DevolucaoVendaService;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.http.MediaType;
import org.springframework.http.HttpStatus;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.mockito.ArgumentCaptor;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.web.server.ResponseStatusException;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.time.LocalDate;
import java.util.List;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@WebMvcTest(controllers = DevolucaoVendaController.class, properties = {
        "novexa.devolucoes.validacao-fiscal-confirmada=true",
        "novexa.devolucoes.ativacao-comercial-autorizada=true"})
@AutoConfigureMockMvc(addFilters = false)
class DevolucaoVendaControllerHttpTest {
    @Autowired MockMvc mvc;
    @MockitoBean DevolucaoVendaService service;

    @AfterEach void limparAutenticacao() { SecurityContextHolder.clearContext(); }

    @Test void confirmaComChaveIdempotenteEDevolveResultado() throws Exception {
        autenticar(PerfilUsuario.GERENTE);
        when(service.confirmar(any(), any())).thenReturn(new DevolucaoVendaResponseDTO(11L, 8L, 4L, 20L,
                LocalDateTime.of(2026, 1, 2, 10, 0), "Motivo", new BigDecimal("0.00"),
                new BigDecimal("5.00"), new BigDecimal("0.00"), new BigDecimal("0.00"), "Gerente", true, List.of(), List.of()));
        var body = """
                {"vendaId":8,"sessaoCaixaId":4,"motivo":"Motivo","itens":[{"itemVendaId":9,"quantidade":1,"condicao":"PROPRIO_PARA_REVENDA"}]}
                """;
        mvc.perform(post("/devolucoes").header("Idempotency-Key", "00000000-0000-0000-0000-000000000001")
                        .contentType(MediaType.APPLICATION_JSON).content(body))
                .andExpect(status().isCreated()).andExpect(jsonPath("$.id").value(11))
                .andExpect(jsonPath("$.comprovanteNaoFiscal").value(true));
        mvc.perform(post("/devolucoes").header("Idempotency-Key", "00000000-0000-0000-0000-000000000001")
                        .contentType(MediaType.APPLICATION_JSON).content(body))
                .andExpect(status().isCreated());
        var captor = ArgumentCaptor.forClass(DevolucaoVendaRequestDTO.class);
        verify(service, times(2)).confirmar(captor.capture(), any());
        org.assertj.core.api.Assertions.assertThat(captor.getAllValues())
                .extracting(DevolucaoVendaRequestDTO::chaveRequisicao).containsOnly(
                        java.util.UUID.fromString("00000000-0000-0000-0000-000000000001"));
    }

    @Test void consultasEncaminhamTenantFiltrosEIdentificadoresAoServico() throws Exception {
        autenticar(PerfilUsuario.OPERADOR);
        when(service.listar(any(), any(), any(), any(), anyInt(), anyInt(), anyString()))
                .thenReturn(new PaginaResponseDTO<DevolucaoVendaResumoDTO>(List.of(), 0, 25, 0, 0));
        mvc.perform(get("/devolucoes?vendaId=8&dataInicial=2026-02-01&dataFinal=2026-02-02"))
                .andExpect(status().isOk()).andExpect(jsonPath("$.items").isEmpty());
        verify(service).listar(7L, 8L, LocalDate.of(2026, 2, 1), LocalDate.of(2026, 2, 2),
                0, 25, "dataHora,desc");

        when(service.consultar(11L, 7L)).thenReturn(new DevolucaoVendaResponseDTO(11L, 8L, 4L, 20L,
                LocalDateTime.of(2026, 2, 2, 10, 0), "Motivo", new BigDecimal("0.00"),
                new BigDecimal("1.00"), new BigDecimal("0.00"), new BigDecimal("0.00"), "Gerente", true, List.of(), List.of()));
        mvc.perform(get("/devolucoes/11")).andExpect(status().isOk()).andExpect(jsonPath("$.vendaId").value(8));
        verify(service).consultar(11L, 7L);

        when(service.elegibilidade(8L, usuario())).thenReturn(new DevolucaoVendaElegibilidadeDTO(8L, true,
                List.of(), br.com.novexa.erp.entity.SituacaoDevolucao.NENHUMA, new BigDecimal("0.00"),
                new BigDecimal("0.00"), 8L, List.of()));
        mvc.perform(get("/devolucoes/vendas/8/elegibilidade"))
                .andExpect(status().isOk()).andExpect(jsonPath("$.elegivel").value(true));
        verify(service).elegibilidade(8L, usuario());
    }

    @Test void bloqueiaPerfilSemPermissaoAntesDeChamarServico() throws Exception {
        autenticar(PerfilUsuario.OPERADOR);
        mvc.perform(post("/devolucoes").header("Idempotency-Key", "00000000-0000-0000-0000-000000000002")
                        .contentType(MediaType.APPLICATION_JSON).content("{\"vendaId\":8,\"sessaoCaixaId\":4,\"motivo\":\"x\",\"itens\":[{\"itemVendaId\":9,\"quantidade\":1,\"condicao\":\"AVARIADO\"}]}"))
                .andExpect(status().isForbidden());
        verifyNoInteractions(service);
    }

    @Test void devolveConflitoDeRegraSemOcultarErroDoServico() throws Exception {
        autenticar(PerfilUsuario.ADMIN);
        when(service.confirmar(any(), any())).thenThrow(new ResponseStatusException(HttpStatus.CONFLICT, "Kit/Combo não pode ser devolvido nesta fase."));
        mvc.perform(post("/devolucoes").header("Idempotency-Key", "00000000-0000-0000-0000-000000000003")
                        .contentType(MediaType.APPLICATION_JSON).content("{\"vendaId\":8,\"sessaoCaixaId\":4,\"motivo\":\"x\",\"itens\":[{\"itemVendaId\":9,\"quantidade\":1,\"condicao\":\"AVARIADO\"}]}"))
                .andExpect(status().isConflict()).andExpect(content().string(org.hamcrest.Matchers.containsString("Kit/Combo")));
    }

    @Test void validaCamposEObrigatoriedadeDaChave() throws Exception {
        autenticar(PerfilUsuario.ADMIN);
        mvc.perform(post("/devolucoes").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"vendaId\":8,\"sessaoCaixaId\":4,\"motivo\":\"x\",\"itens\":[{\"itemVendaId\":9,\"quantidade\":1,\"condicao\":\"AVARIADO\"}]}"))
                .andExpect(status().isBadRequest());
        mvc.perform(post("/devolucoes").header("Idempotency-Key", "00000000-0000-0000-0000-000000000004")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"vendaId\":8,\"sessaoCaixaId\":4,\"motivo\":\"x\",\"itens\":[]}"))
                .andExpect(status().isBadRequest());
        verifyNoInteractions(service);
    }

    private void autenticar(PerfilUsuario perfil) {
        var principal = usuario(perfil);
        SecurityContextHolder.getContext().setAuthentication(
                new UsernamePasswordAuthenticationToken(principal, null, List.of()));
    }

    private UsuarioAutenticado usuario() { return usuario(PerfilUsuario.OPERADOR); }
    private UsuarioAutenticado usuario(PerfilUsuario perfil) {
        return new UsuarioAutenticado(1L, "teste", 7L, perfil);
    }
}
