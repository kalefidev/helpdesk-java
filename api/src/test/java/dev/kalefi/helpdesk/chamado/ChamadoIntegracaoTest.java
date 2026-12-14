package dev.kalefi.helpdesk.chamado;

import com.jayway.jsonpath.JsonPath;
import dev.kalefi.helpdesk.TestcontainersConfiguration;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.web.servlet.MockMvc;

import static org.hamcrest.Matchers.hasItem;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@AutoConfigureMockMvc
@Import(TestcontainersConfiguration.class)
@WithMockUser(username = "ana", roles = "SOLICITANTE")
class ChamadoIntegracaoTest {

    @Autowired
    MockMvc mvc;

    @Test
    void criaEBuscaChamado() throws Exception {
        long id = criar("ALTA");

        mvc.perform(get("/chamados/{id}", id))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("ABERTO"))
                .andExpect(jsonPath("$.solicitante").value("ana"))
                .andExpect(jsonPath("$.slaVencido").value(false));
    }

    @Test
    @WithMockUser(username = "bruno", roles = "TECNICO")
    void segueFluxoDeStatusERecusaTransicaoInvalida() throws Exception {
        long id = criar("MEDIA");

        mudarStatus(id, "EM_ATENDIMENTO").andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("EM_ATENDIMENTO"));
        mudarStatus(id, "FECHADO").andExpect(status().isConflict())
                .andExpect(content().contentType(MediaType.APPLICATION_PROBLEM_JSON))
                .andExpect(jsonPath("$.status").value(409));
    }

    @Test
    void validaCamposObrigatorios() throws Exception {
        mvc.perform(post("/chamados").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"titulo\":\"\",\"descricao\":\"x\"}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.erros.titulo").exists())
                .andExpect(jsonPath("$.erros.prioridade").exists());
    }

    @Test
    void chamadoInexistenteDa404() throws Exception {
        mvc.perform(get("/chamados/{id}", 999999)).andExpect(status().isNotFound());
    }

    @Test
    @WithMockUser(username = "bruno", roles = "TECNICO")
    void listaPaginadaComFiltroDeStatus() throws Exception {
        long id = criar("BAIXA");
        mudarStatus(id, "EM_ATENDIMENTO");

        mvc.perform(get("/chamados").param("status", "EM_ATENDIMENTO").param("size", "50"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content[*].id").value(hasItem((int) id)))
                .andExpect(jsonPath("$.content[*].status").value(org.hamcrest.Matchers.everyItem(
                        org.hamcrest.Matchers.is("EM_ATENDIMENTO"))))
                .andExpect(jsonPath("$.page.size").value(50));
    }

    @Test
    void adicionaEListaComentarios() throws Exception {
        long id = criar("MEDIA");

        mvc.perform(post("/chamados/{id}/comentarios", id).contentType(MediaType.APPLICATION_JSON)
                        .content("{\"texto\":\"Reiniciei o roteador\"}"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.autor").value("ana"));
        mvc.perform(get("/chamados/{id}/comentarios", id))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].texto").value("Reiniciei o roteador"));
    }

    private long criar(String prioridade) throws Exception {
        String json = mvc.perform(post("/chamados").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"titulo\":\"Sem internet\",\"descricao\":\"Wi-Fi do 2º andar\",\"prioridade\":\"" + prioridade + "\"}"))
                .andExpect(status().isCreated())
                .andReturn().getResponse().getContentAsString();
        return ((Number) JsonPath.read(json, "$.id")).longValue();
    }

    private org.springframework.test.web.servlet.ResultActions mudarStatus(long id, String status) throws Exception {
        return mvc.perform(patch("/chamados/{id}/status", id).contentType(MediaType.APPLICATION_JSON)
                .content("{\"status\":\"" + status + "\"}"));
    }
}
