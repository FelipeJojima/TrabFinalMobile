package br.edu.quizmultiplayer.data;

/** Recebe o resultado de uma chamada assíncrona, sempre na thread principal. */
@FunctionalInterface
public interface RetornoApi<T> {

    void aoConcluir(Resultado<T> resultado);
}
