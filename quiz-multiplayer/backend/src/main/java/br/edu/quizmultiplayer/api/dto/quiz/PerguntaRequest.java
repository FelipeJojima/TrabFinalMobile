package br.edu.quizmultiplayer.api.dto.quiz;

import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.util.List;

public record PerguntaRequest(
        @NotBlank(message = "O enunciado é obrigatório.")
        @Size(max = 500, message = "O enunciado deve ter até 500 caracteres.")
        String enunciado,
        @NotNull(message = "Informe o tempo limite.")
        @Min(value = 5, message = "O tempo mínimo é 5 segundos.")
        @Max(value = 120, message = "O tempo máximo é 120 segundos.")
        Integer tempoLimiteSegundos,
        @NotNull(message = "Informe as alternativas.")
        @Size(min = 2, max = 4, message = "Cada pergunta deve ter de 2 a 4 alternativas.")
        List<@NotNull(message = "Alternativa não pode ser nula.") @Valid AlternativaRequest> alternativas
) {
}
