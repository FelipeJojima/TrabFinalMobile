package br.edu.quizmultiplayer.api.domain;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import br.edu.quizmultiplayer.api.exception.TransicaoInvalidaException;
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
    void percorreTodasAsPerguntasAteFinalizar() {
        sala.iniciar(INICIO);
        sala.encerrarPerguntaAtual();
        assertThat(sala.possuiProximaPergunta()).isTrue();

        sala.avancar(INICIO.plusSeconds(15));
        assertThat(sala.getStatus()).isEqualTo(StatusSala.PERGUNTA_ATIVA);
        assertThat(sala.numeroPerguntaAtual()).isEqualTo(2);

        sala.encerrarPerguntaAtual();
        assertThat(sala.possuiProximaPergunta()).isFalse();
        sala.avancar(INICIO.plusSeconds(30));
        assertThat(sala.getStatus()).isEqualTo(StatusSala.FINALIZADA);
    }

    @Test
    void naoPermiteAvancarComPerguntaAberta() {
        sala.iniciar(INICIO);
        assertThatThrownBy(() -> sala.avancar(INICIO)).isInstanceOf(TransicaoInvalidaException.class);
    }

    @Test
    void naoPermiteIniciarDuasVezes() {
        sala.iniciar(INICIO);
        assertThatThrownBy(() -> sala.iniciar(INICIO)).isInstanceOf(TransicaoInvalidaException.class);
    }

    @Test
    void anfitriaoPodeEncerrarNoMeioDeUmaPergunta() {
        sala.iniciar(INICIO);
        sala.encerrarPartida();
        assertThat(sala.getStatus()).isEqualTo(StatusSala.FINALIZADA);
        assertThat(sala.tempoRestanteMs(INICIO)).isZero();
    }

    @Test
    void naoPermiteEncerrarDuasVezes() {
        sala.encerrarPartida();
        assertThatThrownBy(sala::encerrarPartida).isInstanceOf(TransicaoInvalidaException.class);
    }

    private static Pergunta pergunta(String enunciado, int segundos) {
        Pergunta p = new Pergunta(enunciado, segundos);
        p.adicionarAlternativa(new Alternativa("Certa", true));
        p.adicionarAlternativa(new Alternativa("Errada", false));
        return p;
    }
}
