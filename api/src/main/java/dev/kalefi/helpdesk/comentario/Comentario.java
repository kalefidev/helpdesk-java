package dev.kalefi.helpdesk.comentario;

import dev.kalefi.helpdesk.chamado.Chamado;
import jakarta.persistence.*;

import java.time.Instant;

@Entity
@Table(name = "comentarios")
public class Comentario {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    private Chamado chamado;
    private String autor;
    private String texto;
    private Instant criadoEm;

    protected Comentario() {
    }

    public Comentario(Chamado chamado, String autor, String texto, Instant agora) {
        this.chamado = chamado;
        this.autor = autor;
        this.texto = texto;
        this.criadoEm = agora;
    }

    public Long getId() { return id; }
    public String getAutor() { return autor; }
    public String getTexto() { return texto; }
    public Instant getCriadoEm() { return criadoEm; }
}
