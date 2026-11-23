package br.edu.quizmultiplayer.api.domain;

import java.util.EnumMap;
import java.util.EnumSet;
import java.util.Map;
import java.util.Set;

/**
 * Estados possíveis de uma sala e as transições permitidas entre eles.
 *
 * <pre>
 * AGUARDANDO_JOGADORES → PERGUNTA_ATIVA ⇄ RESULTADO_PERGUNTA → FINALIZADA
 *
 * O anfitrião também pode encerrar a partida a qualquer momento (→ FINALIZADA).
 * </pre>
 */
public enum StatusSala {
    AGUARDANDO_JOGADORES,
    PERGUNTA_ATIVA,
    RESULTADO_PERGUNTA,
    FINALIZADA;

    private static final Map<StatusSala, Set<StatusSala>> TRANSICOES = new EnumMap<>(StatusSala.class);

    static {
        TRANSICOES.put(AGUARDANDO_JOGADORES, EnumSet.of(PERGUNTA_ATIVA, FINALIZADA));
        TRANSICOES.put(PERGUNTA_ATIVA, EnumSet.of(RESULTADO_PERGUNTA, FINALIZADA));
        TRANSICOES.put(RESULTADO_PERGUNTA, EnumSet.of(PERGUNTA_ATIVA, FINALIZADA));
        TRANSICOES.put(FINALIZADA, EnumSet.noneOf(StatusSala.class));
    }

    public boolean podeIrPara(StatusSala destino) {
        return TRANSICOES.get(this).contains(destino);
    }
}
