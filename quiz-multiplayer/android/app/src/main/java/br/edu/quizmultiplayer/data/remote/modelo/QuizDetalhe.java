package br.edu.quizmultiplayer.data.remote.modelo;

import java.util.Collections;
import java.util.List;

/** Quiz completo, incluindo as alternativas corretas (só para o autor). */
public class QuizDetalhe {

    private final long id;
    private final String titulo;
    private final String descricao;
    private final List<PerguntaDetalhe> perguntas;

    public QuizDetalhe(long id, String titulo, String descricao, List<PerguntaDetalhe> perguntas) {
        this.id = id;
        this.titulo = titulo;
        this.descricao = descricao;
        this.perguntas = perguntas;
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

    public List<PerguntaDetalhe> getPerguntas() {
        return perguntas == null ? Collections.emptyList() : perguntas;
    }
}
