package dev.kalefi.helpdesk;

import dev.kalefi.helpdesk.chamado.ChamadoDtos.NovoChamado;
import dev.kalefi.helpdesk.chamado.ChamadoService;
import dev.kalefi.helpdesk.chamado.Prioridade;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.micrometer.metrics.test.autoconfigure.AutoConfigureMetrics;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Import;
import org.springframework.test.web.servlet.MockMvc;

import static org.hamcrest.Matchers.containsString;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMetrics
@AutoConfigureMockMvc
@Import(TestcontainersConfiguration.class)
class MetricasIntegracaoTest {

    @Autowired
    MockMvc mvc;
    @Autowired
    ChamadoService service;

    @Test
    void expoeMetricasDeChamadosEventosEHttpSemLogin() throws Exception {
        service.criar(new NovoChamado("Mouse", "Quebrou", Prioridade.BAIXA), "ana");
        Thread.sleep(500);

        mvc.perform(get("/actuator/prometheus"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("helpdesk_chamados{status=\"ABERTO\"}")))
                .andExpect(content().string(containsString("helpdesk_eventos_publicados_total")));
    }
}
