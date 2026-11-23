package br.edu.quizmultiplayer.api.exception;

import org.springframework.http.HttpStatus;

/** Recurso solicitado não existe. */
public class RecursoNaoEncontradoException extends NegocioException {

    public RecursoNaoEncontradoException(String mensagem) {
        super(HttpStatus.NOT_FOUND, mensagem);
    }
}
