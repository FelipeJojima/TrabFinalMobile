package br.edu.quizmultiplayer.api.dto;

import java.time.Instant;
import java.util.Map;

/** Formato único de erro devolvido por toda a API. */
public record ErroResponse(
        Instant timestamp,
        int status,
        String erro,
        String mensagem,
        Map<String, String> campos
) {
}
