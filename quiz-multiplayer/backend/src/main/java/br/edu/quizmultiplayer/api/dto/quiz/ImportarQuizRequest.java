package br.edu.quizmultiplayer.api.dto.quiz;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

/** Pedido para gerar um quiz a partir do Open Trivia DB. */
public record ImportarQuizRequest(
        @NotBlank(message = "O título é obrigatório.") @Size(max = 120)
        String titulo,
        @NotNull(message = "Informe a quantidade de perguntas.")
        @Min(value = 1, message = "Mínimo de 1 pergunta.") @Max(value = 20, message = "Máximo de 20 perguntas.")
        Integer quantidade,
        @Pattern(regexp = "easy|medium|hard", message = "Dificuldade deve ser easy, medium ou hard.")
        String dificuldade,
        Integer categoria
) {
}
