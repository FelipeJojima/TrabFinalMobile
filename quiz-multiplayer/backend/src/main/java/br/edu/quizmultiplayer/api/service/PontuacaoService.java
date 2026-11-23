package br.edu.quizmultiplayer.api.service;

import org.springframework.stereotype.Component;

/**
 * Regra de pontuação, sem dependências de banco para ser facilmente testável.
 *
 * <ul>
 *   <li>Acerto imediato vale 1000 pontos; acerto no último instante vale 500.</li>
 *   <li>Acertos consecutivos dão bônus de 100 por acerto anterior na sequência (máximo 500).</li>
 *   <li>Erro vale 0 e zera a sequência.</li>
 * </ul>
 */
@Component
public class PontuacaoService {

    static final int PONTOS_MAXIMOS = 1000;
    static final int BONUS_POR_ACERTO_SEGUIDO = 100;
    static final int BONUS_MAXIMO = 500;

    public ResultadoPontuacao calcular(boolean acertou, long tempoGastoMs, long tempoLimiteMs, int sequenciaAnterior) {
        if (tempoLimiteMs <= 0) {
            throw new IllegalArgumentException("O tempo limite deve ser positivo");
        }
        if (!acertou) {
            return new ResultadoPontuacao(0, 0, 0);
        }
        long tempoConsiderado = Math.max(0, Math.min(tempoGastoMs, tempoLimiteMs));
        double fracaoDoTempo = (double) tempoConsiderado / tempoLimiteMs;
        int pontosBase = (int) Math.round(PONTOS_MAXIMOS * (1 - fracaoDoTempo / 2));

        int novaSequencia = Math.max(0, sequenciaAnterior) + 1;
        int bonus = Math.min((novaSequencia - 1) * BONUS_POR_ACERTO_SEGUIDO, BONUS_MAXIMO);

        return new ResultadoPontuacao(pontosBase + bonus, bonus, novaSequencia);
    }
}
