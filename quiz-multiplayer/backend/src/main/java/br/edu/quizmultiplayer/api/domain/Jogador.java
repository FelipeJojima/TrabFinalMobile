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
import java.time.Instant;

/** Participante anônimo de uma sala, identificado por um token próprio. */
@Entity
@Table(name = "jogadores", uniqueConstraints = @UniqueConstraint(columnNames = {"sala_id", "apelido"}))
public class Jogador {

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

    @Column(name = "entrou_em", nullable = false)
    private Instant entrouEm;

    protected Jogador() {
    }

    public Jogador(Sala sala, String apelido, String token, Instant entrouEm) {
        this.sala = sala;
        this.apelido = apelido;
        this.token = token;
        this.entrouEm = entrouEm;
    }

    public void adicionarPontos(int pontos) {
        this.pontuacao += pontos;
    }

    public Long getId() { return id; }
    public Sala getSala() { return sala; }
    public String getApelido() { return apelido; }
    public String getToken() { return token; }
    public int getPontuacao() { return pontuacao; }
    public Instant getEntrouEm() { return entrouEm; }
}
