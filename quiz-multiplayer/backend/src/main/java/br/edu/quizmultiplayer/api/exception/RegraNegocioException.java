package br.edu.quizmultiplayer.api.exception;

import org.springframework.http.HttpStatus;

/** Requisição válida, mas que viola uma regra de negócio. */
public class RegraNegocioException extends NegocioException {

    public RegraNegocioException(String mensagem) {
        super(HttpStatus.UNPROCESSABLE_ENTITY, mensagem);
    }
}
