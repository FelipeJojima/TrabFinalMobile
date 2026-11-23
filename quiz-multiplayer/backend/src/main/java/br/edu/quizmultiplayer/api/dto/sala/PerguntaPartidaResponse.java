package br.edu.quizmultiplayer.api.dto.sala;

import java.util.List;

/** alternativaCorretaId fica nulo enquanto a pergunta está aberta para respostas. */
public record PerguntaPartidaResponse(
        Long id,
        String enunciado,
        int tempoLimiteSegundos,
        List<AlternativaPartidaResponse> alternativas,
        Long alternativaCorretaId
) {
}
