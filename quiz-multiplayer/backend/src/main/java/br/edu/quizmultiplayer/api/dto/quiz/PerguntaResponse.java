package br.edu.quizmultiplayer.api.dto.quiz;

import java.util.List;

public record PerguntaResponse(
        Long id,
        String enunciado,
        int tempoLimiteSegundos,
        int ordem,
        List<AlternativaResponse> alternativas
) {
}
