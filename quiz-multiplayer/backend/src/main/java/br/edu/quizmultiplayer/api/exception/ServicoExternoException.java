package br.edu.quizmultiplayer.api.exception;

import org.springframework.http.HttpStatus;

/** Falha ao consultar um serviço de terceiros (ex.: Open Trivia DB). */
public class ServicoExternoException extends NegocioException {

    public ServicoExternoException(String mensagem) {
        super(HttpStatus.BAD_GATEWAY, mensagem);
    }

    public ServicoExternoException(String mensagem, Throwable causa) {
        super(HttpStatus.BAD_GATEWAY, mensagem, causa);
    }
}
