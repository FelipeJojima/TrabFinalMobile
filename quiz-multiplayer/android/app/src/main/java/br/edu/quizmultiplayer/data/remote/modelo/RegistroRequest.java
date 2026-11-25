package br.edu.quizmultiplayer.data.remote.modelo;

/** Corpo de POST /api/auth/registro. */
public class RegistroRequest {

    private final String nome;
    private final String email;
    private final String senha;

    public RegistroRequest(String nome, String email, String senha) {
        this.nome = nome;
        this.email = email;
        this.senha = senha;
    }
}
