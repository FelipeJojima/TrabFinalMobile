package br.edu.quizmultiplayer.data.remote.modelo;

import java.util.Collections;
import java.util.List;

/** Fotografia do jogo consultada periodicamente pelo app. */
public class EstadoSala {

    private final String codigo;
    private final String tituloQuiz;
    private final StatusSala status;
    private final int numeroPerguntaAtual;
    private final int totalPerguntas;
    private final long tempoRestanteMs;
    private final int totalJogadores;
    private final long respostasRecebidas;
    private final boolean possuiProximaPergunta;
    private final PerguntaPartida pergunta;
    private final MinhaResposta minhaResposta;
    private final JogadorResumo jogadorAtual;
    private final List<JogadorResumo> jogadores;

    public EstadoSala(String codigo, String tituloQuiz, StatusSala status, int numeroPerguntaAtual, int totalPerguntas, long tempoRestanteMs, int totalJogadores, long respostasRecebidas, boolean possuiProximaPergunta, PerguntaPartida pergunta, MinhaResposta minhaResposta, JogadorResumo jogadorAtual, List<JogadorResumo> jogadores) {
        this.codigo = codigo;
        this.tituloQuiz = tituloQuiz;
        this.status = status;
        this.numeroPerguntaAtual = numeroPerguntaAtual;
        this.totalPerguntas = totalPerguntas;
        this.tempoRestanteMs = tempoRestanteMs;
        this.totalJogadores = totalJogadores;
        this.respostasRecebidas = respostasRecebidas;
        this.possuiProximaPergunta = possuiProximaPergunta;
        this.pergunta = pergunta;
        this.minhaResposta = minhaResposta;
        this.jogadorAtual = jogadorAtual;
        this.jogadores = jogadores;
    }

    public String getCodigo() {
        return codigo;
    }

    public String getTituloQuiz() {
        return tituloQuiz;
    }

    public StatusSala getStatus() {
        return status;
    }

    public int getNumeroPerguntaAtual() {
        return numeroPerguntaAtual;
    }

    public int getTotalPerguntas() {
        return totalPerguntas;
    }

    public long getTempoRestanteMs() {
        return tempoRestanteMs;
    }

    public int getTotalJogadores() {
        return totalJogadores;
    }

    public long getRespostasRecebidas() {
        return respostasRecebidas;
    }

    public boolean isPossuiProximaPergunta() {
        return possuiProximaPergunta;
    }

    public PerguntaPartida getPergunta() {
        return pergunta;
    }

    public MinhaResposta getMinhaResposta() {
        return minhaResposta;
    }

    public JogadorResumo getJogadorAtual() {
        return jogadorAtual;
    }

    public List<JogadorResumo> getJogadores() {
        return jogadores == null ? Collections.emptyList() : jogadores;
    }
}
