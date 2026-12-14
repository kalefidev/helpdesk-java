package dev.kalefi.helpdesk.chamado;

import dev.kalefi.helpdesk.comentario.Comentario;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.time.Instant;

public final class ChamadoDtos {

    private ChamadoDtos() {
    }

    public record NovoChamado(
            @NotBlank @Size(max = 120) String titulo,
            @NotBlank @Size(max = 5000) String descricao,
            @NotNull Prioridade prioridade) {
    }

    public record MudancaStatus(@NotNull Status status) {
    }

    public record NovoComentario(@NotBlank @Size(max = 2000) String texto) {
    }

    public record ChamadoResposta(Long id, String titulo, String descricao, Prioridade prioridade, Status status,
                                  String solicitante, Instant criadoEm, Instant atualizadoEm, Instant prazoSla,
                                  boolean slaVencido) {
        public static ChamadoResposta de(Chamado c) {
            return new ChamadoResposta(c.getId(), c.getTitulo(), c.getDescricao(), c.getPrioridade(), c.getStatus(),
                    c.getSolicitante(), c.getCriadoEm(), c.getAtualizadoEm(), c.getPrazoSla(),
                    c.slaVencido(Instant.now()));
        }
    }

    public record ComentarioResposta(Long id, String autor, String texto, Instant criadoEm) {
        public static ComentarioResposta de(Comentario c) {
            return new ComentarioResposta(c.getId(), c.getAutor(), c.getTexto(), c.getCriadoEm());
        }
    }
}
