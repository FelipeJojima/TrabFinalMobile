package br.edu.quizmultiplayer.data.remote.modelo;

/** Corpo de POST /api/auth/login. */
public class LoginRequest {

    private final String email;
    private final String senha;

    public LoginRequest(String email, String senha) {
        this.email = email;
        this.senha = senha;
    }
}
