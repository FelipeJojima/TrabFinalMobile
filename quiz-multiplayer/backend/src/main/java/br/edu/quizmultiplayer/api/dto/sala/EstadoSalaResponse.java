package br.edu.quizmultiplayer.api.dto.sala;

import br.edu.quizmultiplayer.api.domain.StatusSala;
import java.util.List;

/**
 * Fotografia do jogo consultada periodicamente pelo app.
 * O tempo é enviado como "restante" (e não como horário absoluto) para não depender do relógio do celular.
 */
public record EstadoSalaResponse(
        String codigo,
        String tituloQuiz,
        StatusSala status,
        Long versao,
        int numeroPerguntaAtual,
        int totalPerguntas,
        long tempoRestanteMs,
        int totalJogadores,
        long respostasRecebidas,
        boolean possuiProximaPergunta,
        PerguntaPartidaResponse pergunta,
        MinhaRespostaResponse minhaResposta,
        JogadorResumoResponse jogadorAtual,
        List<JogadorResumoResponse> jogadores
) {
}
