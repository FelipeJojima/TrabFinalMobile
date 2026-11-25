package br.edu.quizmultiplayer.api.domain;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.PostLoad;
import jakarta.persistence.PostPersist;
import jakarta.persistence.Table;
import jakarta.persistence.Transient;
import java.time.Instant;
import org.springframework.data.domain.Persistable;

/**
 * Segredo da aplicação guardado no banco, sempre criptografado. Hoje há um só: o que assina
 * os tokens JWT.
 *
 * <p>Implementa {@link Persistable} para que gravar um segredo novo seja sempre uma inserção:
 * se duas instâncias da API tentarem criar o mesmo segredo ao mesmo tempo, a segunda recebe
 * erro de chave duplicada em vez de sobrescrever o da primeira.
 */
@Entity
@Table(name = "segredos")
public class SegredoArmazenado implements Persistable<String> {

    @Id
    @Column(length = 50)
    private String nome;

    @Column(name = "valor_criptografado", nullable = false, length = 500)
    private String valorCriptografado;

    @Column(name = "criado_em", nullable = false)
    private Instant criadoEm;

    @Transient
    private boolean novo = true;

    protected SegredoArmazenado() {
    }

    public SegredoArmazenado(String nome, String valorCriptografado, Instant criadoEm) {
        this.nome = nome;
        this.valorCriptografado = valorCriptografado;
        this.criadoEm = criadoEm;
    }

    @PostLoad
    @PostPersist
    void marcarComoExistente() {
        this.novo = false;
    }

    @Override
    public String getId() {
        return nome;
    }

    @Override
    public boolean isNew() {
        return novo;
    }

    public String getValorCriptografado() { return valorCriptografado; }
    public Instant getCriadoEm() { return criadoEm; }
}
