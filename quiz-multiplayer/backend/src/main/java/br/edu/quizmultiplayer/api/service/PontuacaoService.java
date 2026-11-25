package br.edu.quizmultiplayer.api.service;

import org.springframework.stereotype.Component;

/**
 * Regra de pontuação, sem dependências de banco para ser facilmente testável:
 * acerto imediato vale 1000 pontos, acerto no último instante vale 500, erro vale 0.
 */
@Component
public class PontuacaoService {

    static final int PONTOS_MAXIMOS = 1000;

    public int calcular(boolean acertou, long tempoGastoMs, long tempoLimiteMs) {
        if (tempoLimiteMs <= 0) {
            throw new IllegalArgumentException("O tempo limite deve ser positivo");
        }
        if (!acertou) {
            return 0;
        }
        long tempoConsiderado = Math.max(0, Math.min(tempoGastoMs, tempoLimiteMs));
        double fracaoDoTempo = (double) tempoConsiderado / tempoLimiteMs;
        return (int) Math.round(PONTOS_MAXIMOS * (1 - fracaoDoTempo / 2));
    }
}
