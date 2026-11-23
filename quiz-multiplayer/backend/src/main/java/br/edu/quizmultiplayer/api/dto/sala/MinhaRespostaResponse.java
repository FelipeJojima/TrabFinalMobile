package br.edu.quizmultiplayer.api.dto.sala;

/** correta e pontos só são revelados no resultado da pergunta. */
public record MinhaRespostaResponse(Long alternativaId, Boolean correta, Integer pontos) {
}
