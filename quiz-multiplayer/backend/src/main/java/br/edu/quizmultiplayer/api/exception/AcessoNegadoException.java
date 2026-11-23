package br.edu.quizmultiplayer.api.exception;

import org.springframework.http.HttpStatus;

/** Usuário autenticado sem permissão sobre o recurso. */
public class AcessoNegadoException extends NegocioException {

    public AcessoNegadoException(String mensagem) {
        super(HttpStatus.FORBIDDEN, mensagem);
    }
}
