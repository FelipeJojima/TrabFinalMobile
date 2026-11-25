package br.edu.quizmultiplayer.data.remote.modelo;

import java.util.Collections;
import java.util.List;

/** alternativaCorretaId fica nulo enquanto a pergunta está aberta. */
public class PerguntaPartida {

    private final long id;
    private final String enunciado;
    private final int tempoLimiteSegundos;
    private final List<AlternativaPartida> alternativas;
    private final Long alternativaCorretaId;

    public PerguntaPartida(long id, String enunciado, int tempoLimiteSegundos, List<AlternativaPartida> alternativas, Long alternativaCorretaId) {
        this.id = id;
        this.enunciado = enunciado;
        this.tempoLimiteSegundos = tempoLimiteSegundos;
        this.alternativas = alternativas;
        this.alternativaCorretaId = alternativaCorretaId;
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

    public List<AlternativaPartida> getAlternativas() {
        return alternativas == null ? Collections.emptyList() : alternativas;
    }

    public Long getAlternativaCorretaId() {
        return alternativaCorretaId;
    }
}
