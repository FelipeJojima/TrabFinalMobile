package br.edu.quizmultiplayer.data.remote.modelo;

import java.util.Collections;
import java.util.List;

public class PerguntaDetalhe {

    private final long id;
    private final String enunciado;
    private final int tempoLimiteSegundos;
    private final int ordem;
    private final List<AlternativaDetalhe> alternativas;

    public PerguntaDetalhe(long id, String enunciado, int tempoLimiteSegundos, int ordem, List<AlternativaDetalhe> alternativas) {
        this.id = id;
        this.enunciado = enunciado;
        this.tempoLimiteSegundos = tempoLimiteSegundos;
        this.ordem = ordem;
        this.alternativas = alternativas;
    }

    public long getId() {
        return id;
    }

    public String getEnunciado() {
        return enunciado;
    }

    public int getTempoLimiteSegundos() {
        return tempoLimiteSegundos;
    }

    public int getOrdem() {
        return ordem;
    }

    public List<AlternativaDetalhe> getAlternativas() {
        return alternativas == null ? Collections.emptyList() : alternativas;
    }
}
