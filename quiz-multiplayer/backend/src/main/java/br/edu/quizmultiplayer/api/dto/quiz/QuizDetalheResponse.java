package br.edu.quizmultiplayer.api.dto.quiz;

import java.util.List;

/** Visão completa do quiz, incluindo as respostas corretas (apenas para o autor). */
public record QuizDetalheResponse(Long id, String titulo, String descricao, List<PerguntaResponse> perguntas) {
}
