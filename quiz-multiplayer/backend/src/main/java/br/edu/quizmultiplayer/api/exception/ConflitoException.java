package br.edu.quizmultiplayer.api.exception;

import org.springframework.http.HttpStatus;

/** Operação conflita com o estado atual dos dados. */
public class ConflitoException extends NegocioException {

    public ConflitoException(String mensagem) {
        super(HttpStatus.CONFLICT, mensagem);
    }
}
