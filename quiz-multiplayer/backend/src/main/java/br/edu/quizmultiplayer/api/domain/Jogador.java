package br.edu.quizmultiplayer.api.domain;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;
import java.time.Duration;
import java.time.Instant;

/** Participante anônimo de uma sala, identificado por um token próprio. */
@Entity
@Table(name = "jogadores", uniqueConstraints = @UniqueConstraint(columnNames = {"sala_id", "apelido"}))
public class Jogador {

    /** Atividade só é regravada depois deste intervalo, para não escrever no banco a cada consulta. */
    public static final Duration INTERVALO_MINIMO_ATIVIDADE = Duration.ofSeconds(3);

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "sala_id")
    private Sala sala;

    @Column(nullable = false, length = 20)
    private String apelido;

    @Column(nullable = false, unique = true, length = 36)
    private String token;

    @Column(nullable = false)
    private int pontuacao;

    @Column(name = "sequencia_acertos", nullable = false)
    private int sequenciaAcertos;

    @Column(name = "entrou_em", nullable = false)
    private Instant entrouEm;

    /**
     * Última vez que o aparelho do jogador falou com a API. Anulável para que a coluna
     * possa ser adicionada a um banco já existente.
     */
    @Column(name = "ultima_atividade_em")
    private Instant ultimaAtividadeEm;

    protected Jogador() {
    }

    public Jogador(Sala sala, String apelido, String token, Instant entrouEm) {
        this.sala = sala;
        this.apelido = apelido;
        this.token = token;
        this.entrouEm = entrouEm;
        this.ultimaAtividadeEm = entrouEm;
    }

    /**
     * Registra atividade pela entidade. Usado apenas em operações que já travaram a sala
     * (como responder); a consulta de estado usa JogadorRepository#registrarAtividade,
     * que grava só esta coluna.
     */
    public void registrarAtividade(Instant agora) {
        if (ultimaAtividadeEm == null || Duration.between(ultimaAtividadeEm, agora).compareTo(INTERVALO_MINIMO_ATIVIDADE) >= 0) {
            this.ultimaAtividadeEm = agora;
        }
    }

    public void registrarPontuacao(int pontos, int novaSequencia) {
        this.pontuacao += pontos;
        this.sequenciaAcertos = novaSequencia;
    }

    public void zerarSequencia() {
        this.sequenciaAcertos = 0;
    }

    public Long getId() { return id; }
    public Sala getSala() { return sala; }
    public String getApelido() { return apelido; }
    public String getToken() { return token; }
    public int getPontuacao() { return pontuacao; }
    public int getSequenciaAcertos() { return sequenciaAcertos; }
    public Instant getEntrouEm() { return entrouEm; }
    public Instant getUltimaAtividadeEm() { return ultimaAtividadeEm; }
}
