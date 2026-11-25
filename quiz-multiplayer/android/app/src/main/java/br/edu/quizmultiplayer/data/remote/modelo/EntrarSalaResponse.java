package br.edu.quizmultiplayer.data.remote.modelo;

/** O token deve ser enviado no cabeçalho X-Jogador-Token. */
public class EntrarSalaResponse {

    private final long jogadorId;
    private final String apelido;
    private final String token;
    private final String codigo;

    public EntrarSalaResponse(long jogadorId, String apelido, String token, String codigo) {
        this.jogadorId = jogadorId;
        this.apelido = apelido;
        this.token = token;
        this.codigo = codigo;
    }

    public long getJogadorId() {
        return jogadorId;
    }

    public String getApelido() {
        return apelido;
    }

    public String getToken() {
        return token;
    }

    public String getCodigo() {
        return codigo;
    }
}
