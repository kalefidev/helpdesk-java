package dev.kalefi.helpdesk.usuario;

import jakarta.persistence.*;

@Entity
@Table(name = "usuarios")
public class Usuario {

    @Id
    private String login;
    private String nome;
    private String senhaHash;
    @Enumerated(EnumType.STRING)
    private Papel papel;

    protected Usuario() {
    }

    public String getLogin() { return login; }
    public String getNome() { return nome; }
    public String getSenhaHash() { return senhaHash; }
    public Papel getPapel() { return papel; }
}
