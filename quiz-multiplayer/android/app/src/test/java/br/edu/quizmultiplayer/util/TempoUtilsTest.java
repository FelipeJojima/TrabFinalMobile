package br.edu.quizmultiplayer.util;

import static org.junit.Assert.assertEquals;

import org.junit.Test;

public class TempoUtilsTest {

    @Test
    public void descontaOTempoPassadoDesdeORecebimento() {
        assertEquals(7_500L, TempoUtils.restanteMs(10_000, 1_000, 3_500));
    }

    @Test
    public void nuncaFicaNegativo() {
        assertEquals(0L, TempoUtils.restanteMs(2_000, 0, 9_000));
    }

    @Test
    public void fracaoRestanteFicaEntreZeroEUm() {
        assertEquals(0.5f, TempoUtils.fracaoRestante(10_000, 20), 0.0001f);
        assertEquals(1f, TempoUtils.fracaoRestante(50_000, 20), 0.0001f);
        assertEquals(0f, TempoUtils.fracaoRestante(1_000, 0), 0.0001f);
    }

    @Test
    public void segundosExibidosArredondamParaCima() {
        assertEquals(3L, TempoUtils.segundosParaExibir(2_001));
        assertEquals(2L, TempoUtils.segundosParaExibir(2_000));
        assertEquals(0L, TempoUtils.segundosParaExibir(0));
    }
}
