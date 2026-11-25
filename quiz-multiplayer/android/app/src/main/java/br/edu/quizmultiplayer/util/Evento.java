package br.edu.quizmultiplayer.util;

/**
 * Valor que deve ser tratado uma única vez (navegação, mensagens). Evita, por exemplo,
 * que uma mensagem reapareça quando a tela é recriada ao girar o aparelho.
 */
public class Evento<T> {

    private final T conteudo;
    private boolean tratado;

    public Evento(T conteudo) {
        this.conteudo = conteudo;
    }

    /** Devolve o conteúdo na primeira chamada e nulo nas seguintes. */
    public T consumir() {
        if (tratado) {
            return null;
        }
        tratado = true;
        return conteudo;
    }

    public T espiar() {
        return conteudo;
    }
}
