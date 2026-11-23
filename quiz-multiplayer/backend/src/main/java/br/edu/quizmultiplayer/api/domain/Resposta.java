package br.edu.quizmultiplayer.api.domain;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Index;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;
import java.time.Instant;

/** A restrição única garante, no próprio banco, uma resposta por jogador em cada pergunta. */
@Entity
@Table(
        name = "respostas",
        uniqueConstraints = @UniqueConstraint(columnNames = {"jogador_id", "pergunta_id"}),
        indexes = @Index(name = "idx_respostas_pergunta", columnList = "pergunta_id"))
public class Resposta {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "jogador_id")
    private Jogador jogador;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "pergunta_id")
    private Pergunta pergunta;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "alternativa_id")
    private Alternativa alternativa;

    @Column(name = "tempo_gasto_ms", nullable = false)
    private long tempoGastoMs;

    @Column(nullable = false)
    private boolean correta;

    @Column(nullable = false)
    private int pontos;

    @Column(name = "respondida_em", nullable = false)
    private Instant respondidaEm;

    protected Resposta() {
    }

    public Resposta(Jogador jogador, Pergunta pergunta, Alternativa alternativa,
                    long tempoGastoMs, int pontos, Instant respondidaEm) {
        this.jogador = jogador;
        this.pergunta = pergunta;
        this.alternativa = alternativa;
        this.tempoGastoMs = tempoGastoMs;
        this.correta = alternativa.isCorreta();
        this.pontos = pontos;
        this.respondidaEm = respondidaEm;
    }

    public Long getId() { return id; }
    public Jogador getJogador() { return jogador; }
    public Pergunta getPergunta() { return pergunta; }
    public Alternativa getAlternativa() { return alternativa; }
    public long getTempoGastoMs() { return tempoGastoMs; }
    public boolean isCorreta() { return correta; }
    public int getPontos() { return pontos; }
    public Instant getRespondidaEm() { return respondidaEm; }
}
