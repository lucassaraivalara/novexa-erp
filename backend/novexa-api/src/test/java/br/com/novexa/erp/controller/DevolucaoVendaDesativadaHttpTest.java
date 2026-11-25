package br.com.novexa.erp.controller;

import br.com.novexa.erp.service.DevolucaoVendaService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import static org.mockito.Mockito.verifyNoInteractions;
import static org.springframework.http.MediaType.APPLICATION_JSON;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(controllers = DevolucaoVendaController.class)
@AutoConfigureMockMvc(addFilters = false)
class DevolucaoVendaDesativadaHttpTest {
    @Autowired MockMvc mvc;
    @MockitoBean DevolucaoVendaService service;

    @Test void todasAsRotasFicamBloqueadasQuandoPropriedadeNaoEstaHabilitada() throws Exception {
        mvc.perform(get("/devolucoes")).andExpect(status().isLocked());
        mvc.perform(get("/devolucoes/8")).andExpect(status().isLocked());
        mvc.perform(get("/devolucoes/vendas/8/elegibilidade")).andExpect(status().isLocked());
        mvc.perform(post("/devolucoes")
                        .header("Idempotency-Key", "00000000-0000-0000-0000-000000000008")
                        .contentType(APPLICATION_JSON)
                        .content("{\"vendaId\":8,\"sessaoCaixaId\":4,\"motivo\":\"teste\",\"itens\":[{\"itemVendaId\":9,\"quantidade\":1,\"condicao\":\"AVARIADO\"}]}"))
                .andExpect(status().isLocked());
        mvc.perform(post("/devolucoes/reembolsos-externos/8/confirmacao")
                        .contentType(APPLICATION_JSON).content("{\"evidencia\":\"teste\"}"))
                .andExpect(status().isLocked());
        verifyNoInteractions(service);
    }
}
