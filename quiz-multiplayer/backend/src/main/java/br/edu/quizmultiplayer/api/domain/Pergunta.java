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
import java.time.Duration;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

@Entity
@Table(name = "perguntas", indexes = @Index(name = "idx_perguntas_quiz", columnList = "quiz_id"))
public class Pergunta {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "quiz_id")
    private Quiz quiz;

    @Column(nullable = false, length = 500)
    private String enunciado;

    @Column(name = "tempo_limite_segundos", nullable = false)
    private int tempoLimiteSegundos;

    @Column(nullable = false)
    private int ordem;

    @OneToMany(mappedBy = "pergunta", cascade = CascadeType.ALL, orphanRemoval = true)
    @OrderBy("ordem ASC")
    private List<Alternativa> alternativas = new ArrayList<>();

    protected Pergunta() {
    }

    public Pergunta(String enunciado, int tempoLimiteSegundos) {
        this.enunciado = enunciado;
        this.tempoLimiteSegundos = tempoLimiteSegundos;
    }

    void vincular(Quiz quiz, int ordem) {
        this.quiz = quiz;
        this.ordem = ordem;
    }

    public void adicionarAlternativa(Alternativa alternativa) {
        alternativa.vincular(this, alternativas.size());
        alternativas.add(alternativa);
    }

    public Alternativa alternativaCorreta() {
        return alternativas.stream()
                .filter(Alternativa::isCorreta)
                .findFirst()
                .orElseThrow(() -> new IllegalStateException("Pergunta " + id + " sem alternativa correta"));
    }

    public Duration tempoLimite() {
        return Duration.ofSeconds(tempoLimiteSegundos);
    }

    public Long getId() { return id; }
    public Quiz getQuiz() { return quiz; }
    public String getEnunciado() { return enunciado; }
    public int getTempoLimiteSegundos() { return tempoLimiteSegundos; }
    public int getOrdem() { return ordem; }

    public List<Alternativa> getAlternativas() {
        return Collections.unmodifiableList(alternativas);
    }
}
