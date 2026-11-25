package br.edu.quizmultiplayer.data;

/**
 * Resultado de uma operação remota: ou traz os dados, ou uma mensagem de erro já pronta
 * para exibir. Assim, nenhuma exceção de rede chega à interface.
 */
public final class Resultado<T> {

    private final T dados;
    private final String mensagemErro;
    private final Integer codigoHttp;

    private Resultado(T dados, String mensagemErro, Integer codigoHttp) {
        this.dados = dados;
        this.mensagemErro = mensagemErro;
        this.codigoHttp = codigoHttp;
    }

    public static <T> Resultado<T> sucesso(T dados) {
        return new Resultado<>(dados, null, null);
    }

    public static <T> Resultado<T> erro(String mensagem) {
        return erro(mensagem, null);
    }

    public static <T> Resultado<T> erro(String mensagem, Integer codigoHttp) {
        return new Resultado<>(null, mensagem, codigoHttp);
    }

    public boolean isSucesso() {
        return mensagemErro == null;
    }

    public T getDados() {
        return dados;
    }

    public String getMensagemErro() {
        return mensagemErro;
    }

    public boolean temCodigoHttp(int codigo) {
        return codigoHttp != null && codigoHttp == codigo;
    }
}
