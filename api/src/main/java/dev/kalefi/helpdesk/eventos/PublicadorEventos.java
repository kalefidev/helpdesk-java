package dev.kalefi.helpdesk.eventos;

import io.micrometer.core.instrument.MeterRegistry;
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
    private final MeterRegistry metricas;

    PublicadorEventos(RabbitTemplate rabbit, MeterRegistry metricas) {
        this.rabbit = rabbit;
        this.metricas = metricas;
    }

    @TransactionalEventListener
    void publicar(EventoChamado evento) {
        var correlacao = new CorrelationData(evento.idEvento().toString());
        rabbit.convertAndSend(RabbitConfig.EXCHANGE, evento.tipo(), evento, correlacao);
        correlacao.getFuture().whenComplete((confirm, erro) -> {
            boolean ok = erro == null && confirm.isAck();
            metricas.counter("helpdesk.eventos.publicados", "tipo", evento.tipo(), "resultado", ok ? "confirmado" : "falhou")
                    .increment();
            if (!ok) {
                log.error("Evento {} nao confirmado pelo broker", evento.idEvento(), erro);
            }
        });
    }
}
