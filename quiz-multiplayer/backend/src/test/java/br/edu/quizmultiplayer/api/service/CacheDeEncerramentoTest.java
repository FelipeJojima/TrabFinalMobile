package br.edu.quizmultiplayer.api.service;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.Instant;
import org.junit.jupiter.api.Test;

class CacheDeEncerramentoTest {

    private static final Instant AGORA = Instant.parse("2026-01-01T12:00:00Z");
    private final CacheDeEncerramento cache = new CacheDeEncerramento();

    @Test
    void semEntradaNaoHaValor() {
        assertThat(cache.consultar(1L, 10L, AGORA)).isEmpty();
    }

    @Test
    void devolveOValorDentroDaValidade() {
        cache.guardar(1L, 10L, AGORA, true);
        assertThat(cache.consultar(1L, 10L, AGORA.plusMillis(500))).contains(true);
    }

    @Test
    void expiraDepoisDaValidade() {
        cache.guardar(1L, 10L, AGORA, false);
        assertThat(cache.consultar(1L, 10L, AGORA.plus(CacheDeEncerramento.VALIDADE))).isEmpty();
    }

    @Test
    void outraPerguntaDaMesmaSalaNaoAproveitaOValor() {
        cache.guardar(1L, 10L, AGORA, false);
        assertThat(cache.consultar(1L, 11L, AGORA)).isEmpty();
    }

    @Test
    void invalidarRemoveAEntradaDaSala() {
        cache.guardar(1L, 10L, AGORA, false);
        cache.guardar(2L, 20L, AGORA, false);
        cache.invalidar(1L);
        assertThat(cache.consultar(1L, 10L, AGORA)).isEmpty();
        assertThat(cache.consultar(2L, 20L, AGORA)).contains(false);
    }
}
