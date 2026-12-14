package dev.kalefi.helpdesk.chamado;

public class NaoEncontradoException extends RuntimeException {
    public NaoEncontradoException(Long id) {
        super("Chamado " + id + " não encontrado");
    }
}
