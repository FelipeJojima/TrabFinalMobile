package br.edu.quizmultiplayer.api.dto.sala;

import jakarta.validation.constraints.NotNull;

public record CriarSalaRequest(@NotNull(message = "Informe o quiz.") Long quizId) {
}
