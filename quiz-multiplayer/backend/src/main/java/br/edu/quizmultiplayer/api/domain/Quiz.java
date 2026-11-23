package br.edu.quizmultiplayer.api.domain;

import jakarta.persistence.CascadeType;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Index;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.OneToMany;
import jakarta.persistence.OrderBy;
import jakarta.persistence.Table;
import java.time.Instant;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

@Entity
@Table(name = "quizzes", indexes = @Index(name = "idx_quizzes_autor", columnList = "autor_id"))
public class Quiz {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, length = 120)
    private String titulo;

    @Column(length = 500)
    private String descricao;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "autor_id")
    private Usuario autor;

    @OneToMany(mappedBy = "quiz", cascade = CascadeType.ALL, orphanRemoval = true)
    @OrderBy("ordem ASC")
    private List<Pergunta> perguntas = new ArrayList<>();

    @Column(name = "criado_em", nullable = false)
    private Instant criadoEm;

    protected Quiz() {
    }

    public Quiz(String titulo, String descricao, Usuario autor) {
        this.titulo = titulo;
        this.descricao = descricao;
        this.autor = autor;
        this.criadoEm = Instant.now();
    }

    public void atualizarDados(String titulo, String descricao) {
        this.titulo = titulo;
        this.descricao = descricao;
    }

    public void adicionarPergunta(Pergunta pergunta) {
        pergunta.vincular(this, perguntas.size());
        perguntas.add(pergunta);
    }

    public void substituirPerguntas(List<Pergunta> novasPerguntas) {
        perguntas.clear();
        novasPerguntas.forEach(this::adicionarPergunta);
    }

    public boolean pertenceA(Long usuarioId) {
        return autor.getId().equals(usuarioId);
    }

    public Long getId() { return id; }
    public String getTitulo() { return titulo; }
    public String getDescricao() { return descricao; }
    public Usuario getAutor() { return autor; }
    public Instant getCriadoEm() { return criadoEm; }

    public List<Pergunta> getPerguntas() {
        return Collections.unmodifiableList(perguntas);
    }
}
