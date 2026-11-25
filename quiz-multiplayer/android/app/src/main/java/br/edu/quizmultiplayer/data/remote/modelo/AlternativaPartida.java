package br.edu.quizmultiplayer.data.remote.modelo;

/** totalRespostas só vem preenchido depois que a pergunta encerra. */
public class AlternativaPartida {

    private final long id;
    private final String texto;
    private final Long totalRespostas;

    public AlternativaPartida(long id, String texto, Long totalRespostas) {
        this.id = id;
        this.texto = texto;
        this.totalRespostas = totalRespostas;
    }

    public long getId() {
        return id;
    }

    public String getTexto() {
        return texto;
    }

    public Long getTotalRespostas() {
        return totalRespostas;
    }
}
