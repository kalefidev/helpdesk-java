package dev.kalefi.helpdesk.eventos;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.amqp.rabbit.connection.CorrelationData;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.stereotype.Component;
import org.springframework.transaction.event.TransactionalEventListener;

/** Publica só depois do commit: rollback não gera evento. Confirmação do broker vem no log. */
@Component
class PublicadorEventos {

    private static final Logger log = LoggerFactory.getLogger(PublicadorEventos.class);
    private final RabbitTemplate rabbit;

    PublicadorEventos(RabbitTemplate rabbit) {
        this.rabbit = rabbit;
    }

    @TransactionalEventListener
    void publicar(EventoChamado evento) {
        var correlacao = new CorrelationData(evento.idEvento().toString());
        rabbit.convertAndSend(RabbitConfig.EXCHANGE, evento.tipo(), evento, correlacao);
        correlacao.getFuture().whenComplete((confirm, erro) -> {
            if (erro != null || !confirm.isAck()) {
                log.error("Evento {} nao confirmado pelo broker", evento.idEvento(), erro);
            }
        });
    }
}
