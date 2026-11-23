package br.edu.quizmultiplayer.api.domain;

import static br.edu.quizmultiplayer.api.domain.StatusSala.AGUARDANDO_JOGADORES;
import static br.edu.quizmultiplayer.api.domain.StatusSala.FINALIZADA;
import static br.edu.quizmultiplayer.api.domain.StatusSala.PERGUNTA_ATIVA;
import static br.edu.quizmultiplayer.api.domain.StatusSala.RESULTADO_PERGUNTA;
import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;

class StatusSalaTest {

    @Test
    void transicoesPermitidas() {
        assertThat(AGUARDANDO_JOGADORES.podeIrPara(PERGUNTA_ATIVA)).isTrue();
        assertThat(PERGUNTA_ATIVA.podeIrPara(RESULTADO_PERGUNTA)).isTrue();
        assertThat(RESULTADO_PERGUNTA.podeIrPara(PERGUNTA_ATIVA)).isTrue();
        assertThat(RESULTADO_PERGUNTA.podeIrPara(FINALIZADA)).isTrue();
        assertThat(PERGUNTA_ATIVA.podeIrPara(FINALIZADA)).isTrue();
        assertThat(AGUARDANDO_JOGADORES.podeIrPara(FINALIZADA)).isTrue();
    }

    @Test
    void transicoesProibidas() {
        assertThat(AGUARDANDO_JOGADORES.podeIrPara(RESULTADO_PERGUNTA)).isFalse();
        assertThat(RESULTADO_PERGUNTA.podeIrPara(AGUARDANDO_JOGADORES)).isFalse();
        assertThat(PERGUNTA_ATIVA.podeIrPara(PERGUNTA_ATIVA)).isFalse();
        for (StatusSala destino : StatusSala.values()) {
            assertThat(FINALIZADA.podeIrPara(destino)).isFalse();
        }
    }
}
