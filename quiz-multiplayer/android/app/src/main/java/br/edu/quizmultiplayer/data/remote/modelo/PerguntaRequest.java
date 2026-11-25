package br.edu.quizmultiplayer.data.remote.modelo;

import java.util.Collections;
import java.util.List;

public class PerguntaRequest {

    private final String enunciado;
    private final int tempoLimiteSegundos;
    private final List<AlternativaRequest> alternativas;

    public PerguntaRequest(String enunciado, int tempoLimiteSegundos, List<AlternativaRequest> alternativas) {
        this.enunciado = enunciado;
        this.tempoLimiteSegundos = tempoLimiteSegundos;
        this.alternativas = alternativas;
    }

    public String getEnunciado() {
        return enunciado;
    }

    public int getTempoLimiteSegundos() {
        return tempoLimiteSegundos;
    }

    public List<AlternativaRequest> getAlternativas() {
        return alternativas == null ? Collections.emptyList() : alternativas;
    }
}
