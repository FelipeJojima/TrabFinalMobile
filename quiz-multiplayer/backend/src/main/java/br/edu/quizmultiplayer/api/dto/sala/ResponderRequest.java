package br.edu.quizmultiplayer.api.dto.sala;

import jakarta.validation.constraints.NotNull;

public record ResponderRequest(@NotNull(message = "Informe a alternativa escolhida.") Long alternativaId) {
}
