package dev.kalefi.helpdesk.chamado;

import jakarta.persistence.*;

import java.time.Instant;

@Entity
@Table(name = "chamados")
public class Chamado {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    private String titulo;
    private String descricao;
    @Enumerated(EnumType.STRING)
    private Prioridade prioridade;
    @Enumerated(EnumType.STRING)
    private Status status;
    private String solicitante;
    private Instant criadoEm;
    private Instant atualizadoEm;
    private Instant prazoSla;

    protected Chamado() {
    }

    public Chamado(String titulo, String descricao, Prioridade prioridade, String solicitante, Instant agora) {
        this.titulo = titulo;
        this.descricao = descricao;
        this.prioridade = prioridade;
        this.solicitante = solicitante;
        this.status = Status.ABERTO;
        this.criadoEm = agora;
        this.atualizadoEm = agora;
        this.prazoSla = agora.plus(prioridade.sla());
    }

    public void mudarStatus(Status novo, Instant agora) {
        if (!status.podeIrPara(novo)) {
            throw new TransicaoInvalidaException(status, novo);
        }
        this.status = novo;
        this.atualizadoEm = agora;
    }

    public boolean slaVencido(Instant agora) {
        return status.emAndamento() && agora.isAfter(prazoSla);
    }

    public Long getId() { return id; }
    public String getTitulo() { return titulo; }
    public String getDescricao() { return descricao; }
    public Prioridade getPrioridade() { return prioridade; }
    public Status getStatus() { return status; }
    public String getSolicitante() { return solicitante; }
    public Instant getCriadoEm() { return criadoEm; }
    public Instant getAtualizadoEm() { return atualizadoEm; }
    public Instant getPrazoSla() { return prazoSla; }
}
