package br.edu.quizmultiplayer.data.remote.modelo;

public class RespostaRegistrada {

    private final long perguntaId;
    private final long alternativaId;
    private final String mensagem;

    public RespostaRegistrada(long perguntaId, long alternativaId, String mensagem) {
        this.perguntaId = perguntaId;
        this.alternativaId = alternativaId;
        this.mensagem = mensagem;
    }

    public long getPerguntaId() {
        return perguntaId;
    }

    public long getAlternativaId() {
        return alternativaId;
    }

    public String getMensagem() {
        return mensagem;
    }
}
