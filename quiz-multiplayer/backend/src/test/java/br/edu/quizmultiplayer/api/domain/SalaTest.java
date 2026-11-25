package br.edu.quizmultiplayer.api.domain;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import br.edu.quizmultiplayer.api.exception.NegocioException;
import java.time.Instant;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class SalaTest {

    private static final Instant INICIO = Instant.parse("2026-01-01T12:00:00Z");
    private Sala sala;

    @BeforeEach
    void criarSala() {
        Quiz quiz = new Quiz("Teste", null, new Usuario("Ana", "ana@teste.com", "hash"));
        quiz.adicionarPergunta(pergunta("P1", 10));
        quiz.adicionarPergunta(pergunta("P2", 10));
        sala = new Sala("ABC123", quiz, quiz.getAutor(), INICIO);
    }

    @Test
    void comecaAguardandoJogadores() {
        assertThat(sala.getStatus()).isEqualTo(StatusSala.AGUARDANDO_JOGADORES);
        assertThat(sala.perguntaAtual()).isEmpty();
        assertThat(sala.numeroPerguntaAtual()).isZero();
    }

    @Test
    void iniciarAbreAPrimeiraPergunta() {
        sala.iniciar(INICIO);
        assertThat(sala.getStatus()).isEqualTo(StatusSala.PERGUNTA_ATIVA);
        assertThat(sala.perguntaAtual()).get().extracting(Pergunta::getEnunciado).isEqualTo("P1");
        assertThat(sala.numeroPerguntaAtual()).isEqualTo(1);
    }

    @Test
    void calculaTempoRestanteEEsgotado() {
        sala.iniciar(INICIO);
        assertThat(sala.tempoRestanteMs(INICIO.plusSeconds(4))).isEqualTo(6_000);
        assertThat(sala.tempoEsgotado(INICIO.plusSeconds(9))).isFalse();
        assertThat(sala.tempoEsgotado(INICIO.plusSeconds(10))).isTrue();
        assertThat(sala.tempoRestanteMs(INICIO.plusSeconds(30))).isZero();
    }

    @Test
    void oRelogioConduzAPartidaAteOFim() {
        sala.iniciar(INICIO);

        sala.atualizarPeloRelogio(INICIO.plusSeconds(10));             // tempo da pergunta 1 acabou
        assertThat(sala.getStatus()).isEqualTo(StatusSala.RESULTADO_PERGUNTA);
        assertThat(sala.tempoRestanteMs(INICIO.plusSeconds(12))).isEqualTo(3_000);

        sala.atualizarPeloRelogio(INICIO.plusSeconds(15));             // fim do intervalo
        assertThat(sala.getStatus()).isEqualTo(StatusSala.PERGUNTA_ATIVA);
        assertThat(sala.numeroPerguntaAtual()).isEqualTo(2);

        sala.atualizarPeloRelogio(INICIO.plusSeconds(25));
        sala.atualizarPeloRelogio(INICIO.plusSeconds(30));             // fim do último intervalo
        assertThat(sala.getStatus()).isEqualTo(StatusSala.FINALIZADA);
    }

    @Test
    void semTransicaoVencidaORelogioNaoMudaNada() {
        sala.iniciar(INICIO);
        assertThat(sala.possuiTransicaoPendente(INICIO.plusSeconds(9))).isFalse();
        sala.atualizarPeloRelogio(INICIO.plusSeconds(9));
        assertThat(sala.getStatus()).isEqualTo(StatusSala.PERGUNTA_ATIVA);
    }

    @Test
    void naoPermiteIniciarDuasVezes() {
        sala.iniciar(INICIO);
        assertThatThrownBy(() -> sala.iniciar(INICIO)).isInstanceOf(NegocioException.class);
    }

    private static Pergunta pergunta(String enunciado, int segundos) {
        Pergunta p = new Pergunta(enunciado, segundos);
        p.adicionarAlternativa(new Alternativa("Certa", true));
        p.adicionarAlternativa(new Alternativa("Errada", false));
        return p;
    }
}
