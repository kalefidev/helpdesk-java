package dev.kalefi.helpdesk.seguranca;

import com.jayway.jsonpath.JsonPath;
import dev.kalefi.helpdesk.TestcontainersConfiguration;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Import;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

import static org.hamcrest.Matchers.everyItem;
import static org.hamcrest.Matchers.is;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@AutoConfigureMockMvc
@Import(TestcontainersConfiguration.class)
class SegurancaIntegracaoTest {

    private static final String CHAMADO = "{\"titulo\":\"Teclado\",\"descricao\":\"Teclas falhando\",\"prioridade\":\"BAIXA\"}";

    @Autowired
    MockMvc mvc;

    @Test
    void semTokenDa401() throws Exception {
        mvc.perform(get("/chamados")).andExpect(status().isUnauthorized());
    }

    @Test
    void probesDoKubernetesSemToken() throws Exception {
        mvc.perform(get("/actuator/health/liveness")).andExpect(status().isOk());
        mvc.perform(get("/actuator/health/readiness")).andExpect(status().isOk());
    }

    @Test
    void tokenInvalidoDa401() throws Exception {
        mvc.perform(get("/chamados").header(HttpHeaders.AUTHORIZATION, "Bearer abc.def.ghi"))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void senhaErradaDa401() throws Exception {
        mvc.perform(post("/auth/login").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"login\":\"ana\",\"senha\":\"errada\"}"))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void solicitanteNaoMudaStatusDa403() throws Exception {
        String ana = token("ana");
        long id = criar(ana);

        mvc.perform(patch("/chamados/{id}/status", id).header(HttpHeaders.AUTHORIZATION, ana)
                        .contentType(MediaType.APPLICATION_JSON).content("{\"status\":\"EM_ATENDIMENTO\"}"))
                .andExpect(status().isForbidden());
    }

    @Test
    void solicitanteSoVeOsSeus() throws Exception {
        String ana = token("ana");
        String carla = token("carla");
        long daCarla = criar(carla);
        criar(ana);

        mvc.perform(get("/chamados/{id}", daCarla).header(HttpHeaders.AUTHORIZATION, ana))
                .andExpect(status().isForbidden());
        mvc.perform(get("/chamados").param("size", "100").header(HttpHeaders.AUTHORIZATION, ana))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content[*].solicitante").value(everyItem(is("ana"))));
    }

    @Test
    void tecnicoVeTodosEMudaStatus() throws Exception {
        String bruno = token("bruno");
        long id = criar(token("carla"));

        mvc.perform(get("/chamados/{id}", id).header(HttpHeaders.AUTHORIZATION, bruno))
                .andExpect(status().isOk());
        mvc.perform(patch("/chamados/{id}/status", id).header(HttpHeaders.AUTHORIZATION, bruno)
                        .contentType(MediaType.APPLICATION_JSON).content("{\"status\":\"EM_ATENDIMENTO\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("EM_ATENDIMENTO"));
    }

    @Test
    void documentacaoOpenApiEhPublica() throws Exception {
        mvc.perform(get("/v3/api-docs")).andExpect(status().isOk())
                .andExpect(jsonPath("$.paths['/chamados']").exists());
        mvc.perform(get("/swagger-ui/index.html")).andExpect(status().isOk());
    }

    private String token(String login) throws Exception {
        String json = mvc.perform(post("/auth/login").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"login\":\"" + login + "\",\"senha\":\"senha123\"}"))
                .andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString();
        return "Bearer " + JsonPath.read(json, "$.token");
    }

    private long criar(String token) throws Exception {
        String json = mvc.perform(post("/chamados").header(HttpHeaders.AUTHORIZATION, token)
                        .contentType(MediaType.APPLICATION_JSON).content(CHAMADO))
                .andExpect(status().isCreated())
                .andReturn().getResponse().getContentAsString();
        return ((Number) JsonPath.read(json, "$.id")).longValue();
    }
}
