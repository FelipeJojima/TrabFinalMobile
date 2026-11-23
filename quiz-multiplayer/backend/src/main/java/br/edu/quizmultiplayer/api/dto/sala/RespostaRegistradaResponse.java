package br.edu.quizmultiplayer.api.dto.sala;

/** Confirma o recebimento sem revelar se a resposta está correta. */
public record RespostaRegistradaResponse(Long perguntaId, Long alternativaId, String mensagem) {
}
