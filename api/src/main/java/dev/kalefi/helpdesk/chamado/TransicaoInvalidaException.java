package dev.kalefi.helpdesk.chamado;

public class TransicaoInvalidaException extends RuntimeException {
    public TransicaoInvalidaException(Status atual, Status novo) {
        super("Transição inválida: " + atual + " → " + novo);
    }
}
