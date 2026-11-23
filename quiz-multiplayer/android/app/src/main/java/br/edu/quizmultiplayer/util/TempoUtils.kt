package br.edu.quizmultiplayer.util

/**
 * O servidor informa quanto tempo falta no momento da resposta. Entre uma consulta e outra,
 * o app desconta localmente o tempo que passou, usando o relógio monotônico do aparelho.
 */
object TempoUtils {

    fun restanteMs(tempoInformadoMs: Long, recebidoEmMs: Long, agoraMs: Long): Long =
        (tempoInformadoMs - (agoraMs - recebidoEmMs)).coerceAtLeast(0)

    fun fracaoRestante(restanteMs: Long, limiteSegundos: Int): Float =
        if (limiteSegundos <= 0) 0f else (restanteMs / (limiteSegundos * 1000f)).coerceIn(0f, 1f)

    fun segundosParaExibir(restanteMs: Long): Long = (restanteMs + 999) / 1000
}
