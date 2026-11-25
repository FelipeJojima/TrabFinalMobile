package br.edu.quizmultiplayer.data.remote.modelo;

public class JogadorResumo {

    private final int posicao;
    private final String apelido;
    private final int pontuacao;

    public JogadorResumo(int posicao, String apelido, int pontuacao) {
        this.posicao = posicao;
        this.apelido = apelido;
        this.pontuacao = pontuacao;
    }

    public int getPosicao() {
        return posicao;
    }

    public String getApelido() {
        return apelido;
    }

    public int getPontuacao() {
        return pontuacao;
    }
}
