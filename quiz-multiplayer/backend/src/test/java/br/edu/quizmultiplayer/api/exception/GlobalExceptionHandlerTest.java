package br.edu.quizmultiplayer.api.exception;

import static org.assertj.core.api.Assertions.assertThat;

import br.edu.quizmultiplayer.api.dto.ErroResponse;
import jakarta.persistence.PessimisticLockException;
import org.junit.jupiter.api.Test;
import org.springframework.dao.CannotAcquireLockException;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;

class GlobalExceptionHandlerTest {

    private final GlobalExceptionHandler handler = new GlobalExceptionHandler();

    @Test
    void travaEsgotadaViraServicoIndisponivelComNovaTentativa() {
        ResponseEntity<ErroResponse> resposta =
                handler.tratarTravaTemporaria(new CannotAcquireLockException("deadlock detectado"));

        assertThat(resposta.getStatusCode()).isEqualTo(HttpStatus.SERVICE_UNAVAILABLE);
        assertThat(resposta.getHeaders().getFirst(HttpHeaders.RETRY_AFTER)).isEqualTo("1");
        assertThat(resposta.getBody().mensagem()).isNotBlank();
    }

    @Test
    void excecaoDeTravaDoJpaTambemEhTratada() {
        ResponseEntity<ErroResponse> resposta = handler.tratarTravaTemporaria(new PessimisticLockException("timeout"));
        assertThat(resposta.getStatusCode()).isEqualTo(HttpStatus.SERVICE_UNAVAILABLE);
    }
}
