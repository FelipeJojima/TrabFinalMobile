package br.edu.quizmultiplayer.api.domain;

import br.edu.quizmultiplayer.api.exception.TransicaoInvalidaException;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Index;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import jakarta.persistence.Version;
import java.time.Duration;
import java.time.Instant;
import java.util.List;
import java.util.Optional;

/**
 * Uma partida. Concentra as regras de transição de estado e de tempo:
 * o servidor guarda apenas o instante de início da pergunta e calcula o tempo restante
 * a cada consulta, sem precisar de timers ou threads.
 */
@Entity
@Table(name = "salas", indexes = @Index(name = "idx_salas_quiz", columnList = "quiz_id"))
public class Sala {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, unique = true, length = 6)
    private String codigo;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "quiz_id")
    private Quiz quiz;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "anfitriao_id")
    private Usuario anfitriao;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 30)
    private StatusSala status;

    @Column(name = "indice_pergunta_atual", nullable = false)
    private int indicePerguntaAtual;

    @Column(name = "inicio_pergunta_atual")
    private Instant inicioPerguntaAtual;

    @Column(name = "criada_em", nullable = false)
    private Instant criadaEm;

    /** Incrementada a cada mudança de estado; usada para controle de concorrência. */
    @Version
    private Long versao;

    protected Sala() {
    }

    public Sala(String codigo, Quiz quiz, Usuario anfitriao, Instant agora) {
        this.codigo = codigo;
        this.quiz = quiz;
        this.anfitriao = anfitriao;
        this.status = StatusSala.AGUARDANDO_JOGADORES;
        this.indicePerguntaAtual = -1;
        this.criadaEm = agora;
    }

    public void iniciar(Instant agora) {
        exigirStatus(StatusSala.AGUARDANDO_JOGADORES, "iniciar a partida");
        if (quiz.getPerguntas().isEmpty()) {
            throw new IllegalStateException("Quiz sem perguntas não pode ser iniciado");
        }
        abrirPergunta(0, agora);
    }

    public void encerrarPerguntaAtual() {
        transicionarPara(StatusSala.RESULTADO_PERGUNTA);
    }

    /** A partir do resultado de uma pergunta, abre a próxima ou finaliza a partida. */
    public void avancar(Instant agora) {
        exigirStatus(StatusSala.RESULTADO_PERGUNTA, "avançar");
        if (possuiProximaPergunta()) {
            abrirPergunta(indicePerguntaAtual + 1, agora);
        } else {
            transicionarPara(StatusSala.FINALIZADA);
        }
    }

    /** Encerramento antecipado pelo anfitrião, de qualquer estado que não seja o final. */
    public void encerrarPartida() {
        if (status == StatusSala.FINALIZADA) {
            throw new TransicaoInvalidaException("encerrar a partida", status);
        }
        transicionarPara(StatusSala.FINALIZADA);
    }

    public boolean possuiProximaPergunta() {
        return indicePerguntaAtual + 1 < quiz.getPerguntas().size();
    }

    public Optional<Pergunta> perguntaAtual() {
        List<Pergunta> perguntas = quiz.getPerguntas();
        if (indicePerguntaAtual < 0 || indicePerguntaAtual >= perguntas.size()) {
            return Optional.empty();
        }
        return Optional.of(perguntas.get(indicePerguntaAtual));
    }

    public boolean tempoEsgotado(Instant agora) {
        return status == StatusSala.PERGUNTA_ATIVA && !agora.isBefore(fimPerguntaAtual());
    }

    public long tempoRestanteMs(Instant agora) {
        if (status != StatusSala.PERGUNTA_ATIVA) {
            return 0;
        }
        return Math.max(0, Duration.between(agora, fimPerguntaAtual()).toMillis());
    }

    public long tempoDecorridoMs(Instant agora) {
        return Math.max(0, Duration.between(inicioPerguntaAtual, agora).toMillis());
    }

    public int numeroPerguntaAtual() {
        return status == StatusSala.AGUARDANDO_JOGADORES ? 0 : indicePerguntaAtual + 1;
    }

    public boolean pertenceAoAnfitriao(Long usuarioId) {
        return anfitriao.getId().equals(usuarioId);
    }

    private void abrirPergunta(int indice, Instant agora) {
        transicionarPara(StatusSala.PERGUNTA_ATIVA);
        this.indicePerguntaAtual = indice;
        this.inicioPerguntaAtual = agora;
    }

    private Instant fimPerguntaAtual() {
        return inicioPerguntaAtual.plus(perguntaAtual().orElseThrow().tempoLimite());
    }

    private void exigirStatus(StatusSala esperado, String operacao) {
        if (status != esperado) {
            throw new TransicaoInvalidaException(operacao, status);
        }
    }

    private void transicionarPara(StatusSala destino) {
        if (!status.podeIrPara(destino)) {
            throw new TransicaoInvalidaException(status, destino);
        }
        this.status = destino;
    }

    public Long getId() { return id; }
    public String getCodigo() { return codigo; }
    public Quiz getQuiz() { return quiz; }
    public Usuario getAnfitriao() { return anfitriao; }
    public StatusSala getStatus() { return status; }
    public int getIndicePerguntaAtual() { return indicePerguntaAtual; }
    public Instant getInicioPerguntaAtual() { return inicioPerguntaAtual; }
    public Instant getCriadaEm() { return criadaEm; }
    public Long getVersao() { return versao; }
}
