package dev.kalefi.helpdesk.eventos;

import dev.kalefi.helpdesk.chamado.Chamado;

import java.time.Instant;
import java.util.UUID;

/** Evento publicado no RabbitMQ; {@code idEvento} deixa o consumidor idempotente. */
public record EventoChamado(UUID idEvento, String tipo, Long chamadoId, String titulo, String prioridade,
                            String status, String solicitante, Instant ocorridoEm) {

    public static final String CRIADO = "chamado.criado";
    public static final String STATUS_ALTERADO = "chamado.status_alterado";

    public static EventoChamado de(String tipo, Chamado c) {
        return new EventoChamado(UUID.randomUUID(), tipo, c.getId(), c.getTitulo(), c.getPrioridade().name(),
                c.getStatus().name(), c.getSolicitante(), Instant.now());
    }
}
