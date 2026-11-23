package br.edu.quizmultiplayer.api.dto.quiz;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record AlternativaRequest(
        @NotBlank(message = "O texto da alternativa é obrigatório.")
        @Size(max = 200, message = "A alternativa deve ter até 200 caracteres.")
        String texto,
        boolean correta
) {
}
