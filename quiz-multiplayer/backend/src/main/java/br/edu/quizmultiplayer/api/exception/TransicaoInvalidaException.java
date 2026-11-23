package br.edu.quizmultiplayer.api.exception;

import br.edu.quizmultiplayer.api.domain.StatusSala;
import org.springframework.http.HttpStatus;

/** Tentativa de mudar a sala para um estado não permitido pela máquina de estados. */
public class TransicaoInvalidaException extends NegocioException {

    public TransicaoInvalidaException(StatusSala origem, StatusSala destino) {
        super(HttpStatus.CONFLICT, "Transição de estado inválida: " + origem + " → " + destino + ".");
    }

    public TransicaoInvalidaException(String operacao, StatusSala atual) {
        super(HttpStatus.CONFLICT, "Não é possível " + operacao + " quando a sala está em " + atual + ".");
    }
}
