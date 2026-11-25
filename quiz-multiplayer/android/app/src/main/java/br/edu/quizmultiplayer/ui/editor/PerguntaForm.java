package br.edu.quizmultiplayer.ui.editor;

import java.util.Arrays;
import java.util.Collections;
import java.util.List;

/**
 * Estado editável de uma pergunta na tela. A chave identifica a pergunta mesmo quando
 * outras são removidas, e as alternativas sempre têm quatro posições (vazias = não usadas).
 */
public class PerguntaForm {

    public static final int TEMPO_PADRAO = 20;
    public static final int MAX_ALTERNATIVAS = 4;

    private final long chave;
    private String enunciado = "";
    private String tempo = String.valueOf(TEMPO_PADRAO);
    private final String[] alternativas = new String[MAX_ALTERNATIVAS];
    private int indiceCorreta;

    public PerguntaForm(long chave) {
        this.chave = chave;
        Arrays.fill(alternativas, "");
    }

    public PerguntaForm(long chave, String enunciado, String tempo, List<String> alternativas, int indiceCorreta) {
        this(chave);
        this.enunciado = enunciado;
        this.tempo = tempo;
        for (int i = 0; i < Math.min(alternativas.size(), MAX_ALTERNATIVAS); i++) {
            this.alternativas[i] = alternativas.get(i);
        }
        this.indiceCorreta = indiceCorreta;
    }

    public long getChave() { return chave; }
    public String getEnunciado() { return enunciado; }
    public String getTempo() { return tempo; }
    public int getIndiceCorreta() { return indiceCorreta; }

    public String getAlternativa(int indice) {
        return alternativas[indice];
    }

    public List<String> getAlternativas() {
        return Collections.unmodifiableList(Arrays.asList(alternativas));
    }

    public void setEnunciado(String enunciado) { this.enunciado = enunciado; }
    public void setTempo(String tempo) { this.tempo = tempo; }
    public void setIndiceCorreta(int indiceCorreta) { this.indiceCorreta = indiceCorreta; }

    public void setAlternativa(int indice, String texto) {
        alternativas[indice] = texto;
    }
}
