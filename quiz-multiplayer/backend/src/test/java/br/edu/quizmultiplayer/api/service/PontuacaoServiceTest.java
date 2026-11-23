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
        ResultadoPontuacao r = service.calcular(true, 0, LIMITE_MS, 0);
        assertThat(r.pontos()).isEqualTo(1000);
        assertThat(r.novaSequencia()).isEqualTo(1);
        assertThat(r.bonusSequencia()).isZero();
    }

    @Test
    @DisplayName("Acerto no último instante vale metade")
    void acertoNoLimite() {
        assertThat(service.calcular(true, LIMITE_MS, LIMITE_MS, 0).pontos()).isEqualTo(500);
    }

    @Test
    @DisplayName("Acerto na metade do tempo vale 750")
    void acertoNaMetade() {
        assertThat(service.calcular(true, LIMITE_MS / 2, LIMITE_MS, 0).pontos()).isEqualTo(750);
    }

    @Test
    @DisplayName("Tempo além do limite é tratado como o próprio limite")
    void tempoForaDoIntervalo() {
        assertThat(service.calcular(true, LIMITE_MS * 3, LIMITE_MS, 0).pontos()).isEqualTo(500);
        assertThat(service.calcular(true, -500, LIMITE_MS, 0).pontos()).isEqualTo(1000);
    }

    @Test
    @DisplayName("Erro não pontua e zera a sequência")
    void erro() {
        ResultadoPontuacao r = service.calcular(false, 1000, LIMITE_MS, 4);
        assertThat(r.pontos()).isZero();
        assertThat(r.novaSequencia()).isZero();
    }

    @Test
    @DisplayName("Acertos seguidos rendem bônus crescente")
    void bonusDeSequencia() {
        ResultadoPontuacao terceiroAcerto = service.calcular(true, 0, LIMITE_MS, 2);
        assertThat(terceiroAcerto.bonusSequencia()).isEqualTo(200);
        assertThat(terceiroAcerto.pontos()).isEqualTo(1200);
        assertThat(terceiroAcerto.novaSequencia()).isEqualTo(3);
    }

    @Test
    @DisplayName("O bônus de sequência tem teto de 500")
    void tetoDoBonus() {
        assertThat(service.calcular(true, 0, LIMITE_MS, 20).bonusSequencia()).isEqualTo(500);
    }

    @Test
    @DisplayName("Tempo limite inválido é rejeitado")
    void limiteInvalido() {
        assertThatThrownBy(() -> service.calcular(true, 0, 0, 0)).isInstanceOf(IllegalArgumentException.class);
    }
}
