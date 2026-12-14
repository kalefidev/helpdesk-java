package dev.kalefi.helpdesk.chamado;

import io.micrometer.core.instrument.Gauge;
import io.micrometer.core.instrument.MeterRegistry;
import org.springframework.stereotype.Component;

/** Gauge helpdesk_chamados{status}: contagem no banco a cada coleta do Prometheus. */
@Component
class MetricasChamados {

    MetricasChamados(ChamadoRepository chamados, MeterRegistry registro) {
        for (Status status : Status.values()) {
            Gauge.builder("helpdesk.chamados", chamados, r -> r.countByStatus(status))
                    .tag("status", status.name())
                    .description("Chamados por status")
                    .register(registro);
        }
    }
}
