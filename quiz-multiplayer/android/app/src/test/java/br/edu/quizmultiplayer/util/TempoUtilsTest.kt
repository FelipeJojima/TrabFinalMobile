package br.edu.quizmultiplayer.util

import org.junit.Assert.assertEquals
import org.junit.Test

class TempoUtilsTest {

    @Test
    fun `desconta o tempo passado desde o recebimento`() {
        assertEquals(7_500L, TempoUtils.restanteMs(tempoInformadoMs = 10_000, recebidoEmMs = 1_000, agoraMs = 3_500))
    }

    @Test
    fun `nunca fica negativo`() {
        assertEquals(0L, TempoUtils.restanteMs(tempoInformadoMs = 2_000, recebidoEmMs = 0, agoraMs = 9_000))
    }

    @Test
    fun `fracao restante fica entre zero e um`() {
        assertEquals(0.5f, TempoUtils.fracaoRestante(10_000, 20), 0.0001f)
        assertEquals(1f, TempoUtils.fracaoRestante(50_000, 20), 0.0001f)
        assertEquals(0f, TempoUtils.fracaoRestante(1_000, 0), 0.0001f)
    }

    @Test
    fun `segundos exibidos arredondam para cima`() {
        assertEquals(3L, TempoUtils.segundosParaExibir(2_001))
        assertEquals(2L, TempoUtils.segundosParaExibir(2_000))
        assertEquals(0L, TempoUtils.segundosParaExibir(0))
    }
}
