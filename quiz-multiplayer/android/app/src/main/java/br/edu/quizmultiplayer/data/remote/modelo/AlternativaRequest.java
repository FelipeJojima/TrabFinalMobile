package br.edu.quizmultiplayer.data.remote.modelo;

public class AlternativaRequest {

    private final String texto;
    private final boolean correta;

    public AlternativaRequest(String texto, boolean correta) {
        this.texto = texto;
        this.correta = correta;
    }

    public String getTexto() {
        return texto;
    }

    public boolean isCorreta() {
        return correta;
    }
}
