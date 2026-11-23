package br.edu.quizmultiplayer.api.dto.sala;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record EntrarSalaRequest(
        @NotBlank(message = "Informe um apelido.")
        @Size(min = 2, max = 20, message = "O apelido deve ter entre 2 e 20 caracteres.")
        String apelido
) {

    /** Remove espaços antes da validação, para que "  a  " não passe como se tivesse 5 caracteres. */
    public EntrarSalaRequest {
        apelido = apelido == null ? null : apelido.trim();
    }
}
