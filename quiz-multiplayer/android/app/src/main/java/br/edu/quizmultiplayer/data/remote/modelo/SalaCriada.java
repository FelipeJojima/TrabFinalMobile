package br.edu.quizmultiplayer.data.remote.modelo;

public class SalaCriada {

    private final String codigo;
    private final long quizId;
    private final String tituloQuiz;

    public SalaCriada(String codigo, long quizId, String tituloQuiz) {
        this.codigo = codigo;
        this.quizId = quizId;
        this.tituloQuiz = tituloQuiz;
    }

    public String getCodigo() {
        return codigo;
    }

    public long getQuizId() {
        return quizId;
    }

    public String getTituloQuiz() {
        return tituloQuiz;
    }
}
