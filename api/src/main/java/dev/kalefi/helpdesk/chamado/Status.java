package dev.kalefi.helpdesk.chamado;

public enum Status {
    ABERTO, EM_ATENDIMENTO, RESOLVIDO, FECHADO;

    /** Fluxo linear: aberto → em_atendimento → resolvido → fechado. */
    public boolean podeIrPara(Status novo) {
        return novo.ordinal() == ordinal() + 1;
    }

    public boolean emAndamento() {
        return this == ABERTO || this == EM_ATENDIMENTO;
    }
}
