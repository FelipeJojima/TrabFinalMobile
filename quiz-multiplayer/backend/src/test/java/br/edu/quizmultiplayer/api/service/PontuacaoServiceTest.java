package br.edu.quizmultiplayer.api.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

class PontuacaoServiceTest {

    private static final long LIMITE_MS = 20_000;
    private final PontuacaoService service = new PontuacaoService();

    @Test
    @DisplayName("Acerto instantâneo vale a pontuação máxima")
    void acertoInstantaneo() {
        assertThat(service.calcular(true, 0, LIMITE_MS)).isEqualTo(1000);
    }

    @Test
    @DisplayName("Acerto na metade do tempo vale 750 e no último instante vale 500")
    void acertoProporcionalAoTempo() {
        assertThat(service.calcular(true, LIMITE_MS / 2, LIMITE_MS)).isEqualTo(750);
        assertThat(service.calcular(true, LIMITE_MS, LIMITE_MS)).isEqualTo(500);
    }

    @Test
    @DisplayName("Tempo fora do intervalo é ajustado aos limites")
    void tempoForaDoIntervalo() {
        assertThat(service.calcular(true, LIMITE_MS * 3, LIMITE_MS)).isEqualTo(500);
        assertThat(service.calcular(true, -500, LIMITE_MS)).isEqualTo(1000);
    }

    @Test
    @DisplayName("Erro não pontua")
    void erro() {
        assertThat(service.calcular(false, 1000, LIMITE_MS)).isZero();
    }

    @Test
    @DisplayName("Tempo limite inválido é rejeitado")
    void limiteInvalido() {
        assertThatThrownBy(() -> service.calcular(true, 0, 0)).isInstanceOf(IllegalArgumentException.class);
    }
}
