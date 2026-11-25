package br.edu.quizmultiplayer.api.domain;

import br.edu.quizmultiplayer.api.exception.NegocioException;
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
import java.time.Duration;
import java.time.Instant;
import java.util.List;
import java.util.Optional;

/**
 * Uma partida. Concentra as regras de transição de estado e de tempo. O servidor guarda apenas
 * quando a etapa atual começou (a pergunta ou o intervalo de resultado) e, a cada consulta,
 * calcula o tempo restante e faz as transições vencidas, sem precisar de timers ou threads.
 */
@Entity
@Table(name = "salas", indexes = @Index(name = "idx_salas_quiz", columnList = "quiz_id"))
public class Sala {

    /** Tempo em que o resultado de cada pergunta fica na tela antes da próxima abrir sozinha. */
    public static final Duration INTERVALO_ENTRE_PERGUNTAS = Duration.ofSeconds(5);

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

    @Column(name = "inicio_resultado")
    private Instant inicioResultado;

    @Column(name = "criada_em", nullable = false)
    private Instant criadaEm;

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

    /** Fecha a pergunta e começa o intervalo em que todos veem o resultado. */
    public void encerrarPerguntaAtual(Instant agora) {
        transicionarPara(StatusSala.RESULTADO_PERGUNTA);
        this.inicioResultado = agora;
    }

    /** Há uma transição vencida pelo relógio: a pergunta ou o intervalo de resultado acabou. */
    public boolean possuiTransicaoPendente(Instant agora) {
        return tempoEsgotado(agora) || intervaloEncerrado(agora);
    }

    /**
     * Aplica a transição vencida, se houver: encerra a pergunta cujo tempo acabou ou, ao fim do
     * intervalo de resultado, abre a próxima pergunta (ou finaliza a partida).
     */
    public void atualizarPeloRelogio(Instant agora) {
        if (tempoEsgotado(agora)) {
            encerrarPerguntaAtual(agora);
        } else if (intervaloEncerrado(agora)) {
            avancar(agora);
        }
    }

    /** A partir do resultado de uma pergunta, abre a próxima ou finaliza a partida. */
    private void avancar(Instant agora) {
        exigirStatus(StatusSala.RESULTADO_PERGUNTA, "avançar");
        if (possuiProximaPergunta()) {
            abrirPergunta(indicePerguntaAtual + 1, agora);
        } else {
            transicionarPara(StatusSala.FINALIZADA);
        }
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

    public boolean intervaloEncerrado(Instant agora) {
        return status == StatusSala.RESULTADO_PERGUNTA && !agora.isBefore(fimDoIntervalo());
    }

    /** Tempo restante da etapa atual: da pergunta aberta ou do intervalo de resultado. */
    public long tempoRestanteMs(Instant agora) {
        Instant fim = switch (status) {
            case PERGUNTA_ATIVA -> fimPerguntaAtual();
            case RESULTADO_PERGUNTA -> fimDoIntervalo();
            default -> agora;
        };
        return Math.max(0, Duration.between(agora, fim).toMillis());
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

    private Instant fimDoIntervalo() {
        return inicioResultado.plus(INTERVALO_ENTRE_PERGUNTAS);
    }

    private void exigirStatus(StatusSala esperado, String operacao) {
        if (status != esperado) {
            throw NegocioException.conflito("Não é possível " + operacao + " quando a sala está em " + status + ".");
        }
    }

    private void transicionarPara(StatusSala destino) {
        if (!status.podeIrPara(destino)) {
            throw NegocioException.conflito("Transição de estado inválida: " + status + " → " + destino + ".");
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
    public Instant getInicioResultado() { return inicioResultado; }
    public Instant getCriadaEm() { return criadaEm; }
}
