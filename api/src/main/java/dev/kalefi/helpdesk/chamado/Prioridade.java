package dev.kalefi.helpdesk.chamado;

import java.time.Duration;

public enum Prioridade {
    BAIXA(Duration.ofHours(72)),
    MEDIA(Duration.ofHours(24)),
    ALTA(Duration.ofHours(8)),
    CRITICA(Duration.ofHours(4));

    private final Duration sla;

    Prioridade(Duration sla) {
        this.sla = sla;
    }

    public Duration sla() {
        return sla;
    }
}
