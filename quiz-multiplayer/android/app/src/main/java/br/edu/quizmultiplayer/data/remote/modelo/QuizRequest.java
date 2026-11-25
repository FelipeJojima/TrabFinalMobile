package br.edu.quizmultiplayer.data.remote.modelo;

import java.util.Collections;
import java.util.List;

/** Corpo de criação e edição de quiz. */
public class QuizRequest {

    private final String titulo;
    private final String descricao;
    private final List<PerguntaRequest> perguntas;

    public QuizRequest(String titulo, String descricao, List<PerguntaRequest> perguntas) {
        this.titulo = titulo;
        this.descricao = descricao;
        this.perguntas = perguntas;
    }

    public String getTitulo() {
        return titulo;
    }

    public String getDescricao() {
        return descricao;
    }

    public List<PerguntaRequest> getPerguntas() {
        return perguntas == null ? Collections.emptyList() : perguntas;
    }
}
