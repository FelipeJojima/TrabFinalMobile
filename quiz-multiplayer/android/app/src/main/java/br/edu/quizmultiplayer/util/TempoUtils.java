package br.edu.quizmultiplayer.util;

/**
 * O servidor informa quanto tempo falta no momento da resposta. Entre uma consulta e outra,
 * o app desconta localmente o tempo que passou, usando o relógio monotônico do aparelho.
 */
public final class TempoUtils {

    private TempoUtils() {
    }

    public static long restanteMs(long tempoInformadoMs, long recebidoEmMs, long agoraMs) {
        return Math.max(0, tempoInformadoMs - (agoraMs - recebidoEmMs));
    }

    public static float fracaoRestante(long restanteMs, int limiteSegundos) {
        if (limiteSegundos <= 0) {
            return 0f;
        }
        float fracao = restanteMs / (limiteSegundos * 1000f);
        return Math.max(0f, Math.min(1f, fracao));
    }

    public static long segundosParaExibir(long restanteMs) {
        return (restanteMs + 999) / 1000;
    }
}
