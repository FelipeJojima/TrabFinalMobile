package br.edu.quizmultiplayer.api.exception;

import org.springframework.http.HttpStatus;

/**
 * Erro de negócio que já carrega o status HTTP da resposta. Os métodos de fábrica
 * deixam claro, em quem lança, qual é o tipo de problema.
 */
public class NegocioException extends RuntimeException {

    private final HttpStatus status;

    public NegocioException(HttpStatus status, String mensagem) {
        super(mensagem);
        this.status = status;
    }

    /** 404: o recurso pedido não existe. */
    public static NegocioException naoEncontrado(String mensagem) {
        return new NegocioException(HttpStatus.NOT_FOUND, mensagem);
    }

    /** 401: credenciais ausentes ou incorretas. */
    public static NegocioException naoAutorizado(String mensagem) {
        return new NegocioException(HttpStatus.UNAUTHORIZED, mensagem);
    }

    /** 403: usuário identificado, mas sem permissão sobre o recurso. */
    public static NegocioException acessoNegado(String mensagem) {
        return new NegocioException(HttpStatus.FORBIDDEN, mensagem);
    }

    /** 409: a operação conflita com o estado atual (duplicidade, transição inválida). */
    public static NegocioException conflito(String mensagem) {
        return new NegocioException(HttpStatus.CONFLICT, mensagem);
    }

    /** 422: requisição válida, mas que viola uma regra de negócio. */
    public static NegocioException regraViolada(String mensagem) {
        return new NegocioException(HttpStatus.UNPROCESSABLE_ENTITY, mensagem);
    }

    public HttpStatus getStatus() {
        return status;
    }
}
