package br.edu.quizmultiplayer.api.dto.quiz;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.util.List;

public record QuizRequest(
        @NotBlank(message = "O título é obrigatório.")
        @Size(max = 120, message = "O título deve ter até 120 caracteres.")
        String titulo,
        @Size(max = 500, message = "A descrição deve ter até 500 caracteres.")
        String descricao,
        @NotEmpty(message = "O quiz precisa de ao menos uma pergunta.")
        @Size(max = 50, message = "O quiz pode ter no máximo 50 perguntas.")
        List<@NotNull(message = "Pergunta não pode ser nula.") @Valid PerguntaRequest> perguntas
) {
}
