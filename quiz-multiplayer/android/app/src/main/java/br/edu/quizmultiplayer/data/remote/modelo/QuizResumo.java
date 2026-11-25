package br.edu.quizmultiplayer.data.remote.modelo;

/** Item da lista de quizzes do anfitrião. */
public class QuizResumo {

    private final long id;
    private final String titulo;
    private final String descricao;
    private final long totalPerguntas;

    public QuizResumo(long id, String titulo, String descricao, long totalPerguntas) {
        this.id = id;
        this.titulo = titulo;
        this.descricao = descricao;
        this.totalPerguntas = totalPerguntas;
    }

    public long getId() {
        return id;
    }

    public String getTitulo() {
        return titulo;
    }

    public String getDescricao() {
        return descricao;
    }

    public long getTotalPerguntas() {
        return totalPerguntas;
    }
}
