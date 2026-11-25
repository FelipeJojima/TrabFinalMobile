package br.edu.quizmultiplayer.data.remote.modelo;

/** correta e pontos só são revelados no resultado da pergunta. */
public class MinhaResposta {

    private final long alternativaId;
    private final Boolean correta;
    private final Integer pontos;

    public MinhaResposta(long alternativaId, Boolean correta, Integer pontos) {
        this.alternativaId = alternativaId;
        this.correta = correta;
        this.pontos = pontos;
    }

    public long getAlternativaId() {
        return alternativaId;
    }

    public Boolean getCorreta() {
        return correta;
    }

    public Integer getPontos() {
        return pontos;
    }
}
