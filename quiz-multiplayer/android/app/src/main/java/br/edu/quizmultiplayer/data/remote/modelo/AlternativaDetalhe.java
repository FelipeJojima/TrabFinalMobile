package br.edu.quizmultiplayer.data.remote.modelo;

public class AlternativaDetalhe {

    private final long id;
    private final String texto;
    private final boolean correta;

    public AlternativaDetalhe(long id, String texto, boolean correta) {
        this.id = id;
        this.texto = texto;
        this.correta = correta;
    }

    public long getId() {
        return id;
    }

    public String getTexto() {
        return texto;
    }

    public boolean isCorreta() {
        return correta;
    }
}
