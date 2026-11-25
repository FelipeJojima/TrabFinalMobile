package br.edu.quizmultiplayer.data.remote.modelo;

/** JWT devolvido no login e no cadastro. */
public class TokenResponse {

    private final String token;
    private final long usuarioId;
    private final String nome;

    public TokenResponse(String token, long usuarioId, String nome) {
        this.token = token;
        this.usuarioId = usuarioId;
        this.nome = nome;
    }

    public String getToken() {
        return token;
    }

    public long getUsuarioId() {
        return usuarioId;
    }

    public String getNome() {
        return nome;
    }
}
