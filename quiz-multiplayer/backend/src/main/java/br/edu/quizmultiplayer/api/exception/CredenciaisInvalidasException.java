package br.edu.quizmultiplayer.api.exception;

import org.springframework.http.HttpStatus;

/** E-mail ou senha incorretos. */
public class CredenciaisInvalidasException extends NegocioException {

    public CredenciaisInvalidasException() {
        super(HttpStatus.UNAUTHORIZED, "E-mail ou senha incorretos.");
    }
}
