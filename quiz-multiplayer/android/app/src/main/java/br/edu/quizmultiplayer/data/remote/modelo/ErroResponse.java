package br.edu.quizmultiplayer.data.remote.modelo;

import java.util.Collections;
import java.util.Map;

/** Formato único de erro devolvido pela API. */
public class ErroResponse {

    private final Integer status;
    private final String erro;
    private final String mensagem;
    private final Map<String, String> campos;

    public ErroResponse(Integer status, String erro, String mensagem, Map<String, String> campos) {
        this.status = status;
        this.erro = erro;
        this.mensagem = mensagem;
        this.campos = campos;
    }

    public Integer getStatus() {
        return status;
    }

    public String getErro() {
        return erro;
    }

    public String getMensagem() {
        return mensagem;
    }

    public Map<String, String> getCampos() {
        return campos == null ? Collections.emptyMap() : campos;
    }
}
