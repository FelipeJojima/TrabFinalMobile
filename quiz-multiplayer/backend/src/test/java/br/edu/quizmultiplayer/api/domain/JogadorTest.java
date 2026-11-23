package br.edu.quizmultiplayer.api.domain;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.Instant;
import org.junit.jupiter.api.Test;

class JogadorTest {

    private static final Instant ENTRADA = Instant.parse("2026-01-01T12:00:00Z");

    @Test
    void entrarContaComoAtividade() {
        assertThat(novoJogador().getUltimaAtividadeEm()).isEqualTo(ENTRADA);
    }

    @Test
    void atividadeMuitoProximaNaoGeraNovaGravacao() {
        Jogador jogador = novoJogador();
        jogador.registrarAtividade(ENTRADA.plusSeconds(2));
        assertThat(jogador.getUltimaAtividadeEm()).isEqualTo(ENTRADA);
    }

    @Test
    void atividadeDepoisDoIntervaloEhRegistrada() {
        Jogador jogador = novoJogador();
        jogador.registrarAtividade(ENTRADA.plusSeconds(5));
        assertThat(jogador.getUltimaAtividadeEm()).isEqualTo(ENTRADA.plusSeconds(5));
    }

    private static Jogador novoJogador() {
        return new Jogador(null, "Bia", "token", ENTRADA);
    }
}
