package dev.kalefi.helpdesk.eventos;

import dev.kalefi.helpdesk.TestcontainersConfiguration;
import dev.kalefi.helpdesk.chamado.ChamadoDtos.NovoChamado;
import dev.kalefi.helpdesk.chamado.ChamadoService;
import dev.kalefi.helpdesk.chamado.Prioridade;
import dev.kalefi.helpdesk.chamado.Status;
import dev.kalefi.helpdesk.chamado.TransicaoInvalidaException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.amqp.core.Message;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@SpringBootTest
@Import(TestcontainersConfiguration.class)
class EventosIntegracaoTest {

    @Autowired
    ChamadoService service;
    @Autowired
    RabbitTemplate rabbit;

    @BeforeEach
    void esvaziaFila() {
        while (rabbit.receive(RabbitConfig.FILA_NOTIFICACOES) != null) {
        }
    }

    @Test
    void publicaEventosDeCriacaoEMudancaDeStatusNaExchangeHelpdesk() {
        var chamado = service.criar(new NovoChamado("Impressora", "Sem toner", Prioridade.BAIXA), "ana");
        service.mudarStatus(chamado.getId(), Status.EM_ATENDIMENTO);

        Message criado = rabbit.receive(RabbitConfig.FILA_NOTIFICACOES, 5000);
        Message alterado = rabbit.receive(RabbitConfig.FILA_NOTIFICACOES, 5000);

        assertThat(criado.getMessageProperties().getReceivedExchange()).isEqualTo("helpdesk");
        assertThat(criado.getMessageProperties().getReceivedRoutingKey()).isEqualTo("chamado.criado");
        assertThat(new String(criado.getBody()))
                .contains("\"idEvento\"", "\"chamadoId\":" + chamado.getId(), "\"status\":\"ABERTO\"", "\"ocorridoEm\":\"20");
        assertThat(alterado.getMessageProperties().getReceivedRoutingKey()).isEqualTo("chamado.status_alterado");
        assertThat(new String(alterado.getBody())).contains("\"status\":\"EM_ATENDIMENTO\"");
    }

    @Test
    void naoPublicaQuandoATransacaoFalha() {
        var chamado = service.criar(new NovoChamado("VPN", "Caiu", Prioridade.ALTA), "ana");
        rabbit.receive(RabbitConfig.FILA_NOTIFICACOES, 5000);

        assertThatThrownBy(() -> service.mudarStatus(chamado.getId(), Status.FECHADO))
                .isInstanceOf(TransicaoInvalidaException.class);

        assertThat(rabbit.receive(RabbitConfig.FILA_NOTIFICACOES, 1000)).isNull();
    }
}
