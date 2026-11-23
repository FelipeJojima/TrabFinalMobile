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

@Entity
@Table(name = "alternativas", indexes = @Index(name = "idx_alternativas_pergunta", columnList = "pergunta_id"))
public class Alternativa {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "pergunta_id")
    private Pergunta pergunta;

    @Column(nullable = false, length = 200)
    private String texto;

    @Column(nullable = false)
    private boolean correta;

    @Column(nullable = false)
    private int ordem;

    protected Alternativa() {
    }

    public Alternativa(String texto, boolean correta) {
        this.texto = texto;
        this.correta = correta;
    }

    void vincular(Pergunta pergunta, int ordem) {
        this.pergunta = pergunta;
        this.ordem = ordem;
    }

    public Long getId() { return id; }
    public Pergunta getPergunta() { return pergunta; }
    public String getTexto() { return texto; }
    public boolean isCorreta() { return correta; }
    public int getOrdem() { return ordem; }
}
