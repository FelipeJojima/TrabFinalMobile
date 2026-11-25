package br.edu.quizmultiplayer.ui.editor;

import br.edu.quizmultiplayer.data.remote.modelo.AlternativaDetalhe;
import br.edu.quizmultiplayer.data.remote.modelo.AlternativaRequest;
import br.edu.quizmultiplayer.data.remote.modelo.PerguntaDetalhe;
import br.edu.quizmultiplayer.data.remote.modelo.PerguntaRequest;
import br.edu.quizmultiplayer.data.remote.modelo.QuizDetalhe;
import br.edu.quizmultiplayer.data.remote.modelo.QuizRequest;
import java.util.ArrayList;
import java.util.List;
import java.util.function.LongSupplier;

/** Regras de validação e conversão do formulário, isoladas da interface para serem testáveis. */
public final class QuizFormulario {

    private static final int TEMPO_MINIMO = 5;
    private static final int TEMPO_MAXIMO = 120;
    private static final int MINIMO_ALTERNATIVAS = 2;

    private QuizFormulario() {
    }

    /** Devolve a primeira mensagem de erro encontrada, ou nulo se o formulário estiver válido. */
    public static String validar(String titulo, List<PerguntaForm> perguntas) {
        if (titulo.trim().isEmpty()) {
            return "Informe o título do quiz.";
        }
        if (perguntas.isEmpty()) {
            return "Adicione ao menos uma pergunta.";
        }
        for (int i = 0; i < perguntas.size(); i++) {
            PerguntaForm pergunta = perguntas.get(i);
            int numero = i + 1;
            if (pergunta.getEnunciado().trim().isEmpty()) {
                return "Pergunta " + numero + ": informe o enunciado.";
            }
            Integer tempo = paraInteiro(pergunta.getTempo());
            if (tempo == null || tempo < TEMPO_MINIMO || tempo > TEMPO_MAXIMO) {
                return "Pergunta " + numero + ": o tempo deve ficar entre " + TEMPO_MINIMO + " e " + TEMPO_MAXIMO + " segundos.";
            }
            if (contarPreenchidas(pergunta) < MINIMO_ALTERNATIVAS) {
                return "Pergunta " + numero + ": preencha ao menos duas alternativas.";
            }
            if (pergunta.getAlternativa(pergunta.getIndiceCorreta()).trim().isEmpty()) {
                return "Pergunta " + numero + ": a alternativa marcada como correta está vazia.";
            }
        }
        return null;
    }

    /** Alternativas vazias são descartadas; a marcada como correta é preservada. */
    public static QuizRequest paraRequest(String titulo, String descricao, List<PerguntaForm> perguntas) {
        List<PerguntaRequest> requisicoes = new ArrayList<>();
        for (PerguntaForm pergunta : perguntas) {
            List<AlternativaRequest> alternativas = new ArrayList<>();
            for (int i = 0; i < PerguntaForm.MAX_ALTERNATIVAS; i++) {
                String texto = pergunta.getAlternativa(i).trim();
                if (!texto.isEmpty()) {
                    alternativas.add(new AlternativaRequest(texto, i == pergunta.getIndiceCorreta()));
                }
            }
            requisicoes.add(new PerguntaRequest(pergunta.getEnunciado().trim(),
                    Integer.parseInt(pergunta.getTempo().trim()), alternativas));
        }
        String descricaoLimpa = descricao.trim();
        return new QuizRequest(titulo.trim(), descricaoLimpa.isEmpty() ? null : descricaoLimpa, requisicoes);
    }

    /** Converte um quiz vindo da API para o formulário, completando quatro campos de alternativa. */
    public static List<PerguntaForm> paraFormulario(QuizDetalhe quiz, LongSupplier novaChave) {
        List<PerguntaForm> formulario = new ArrayList<>();
        for (PerguntaDetalhe pergunta : quiz.getPerguntas()) {
            List<String> textos = new ArrayList<>();
            int indiceCorreta = 0;
            for (int i = 0; i < pergunta.getAlternativas().size(); i++) {
                AlternativaDetalhe alternativa = pergunta.getAlternativas().get(i);
                textos.add(alternativa.getTexto());
                if (alternativa.isCorreta()) {
                    indiceCorreta = i;
                }
            }
            while (textos.size() < PerguntaForm.MAX_ALTERNATIVAS) {
                textos.add("");
            }
            formulario.add(new PerguntaForm(novaChave.getAsLong(), pergunta.getEnunciado(),
                    String.valueOf(pergunta.getTempoLimiteSegundos()), textos, indiceCorreta));
        }
        return formulario;
    }

    private static int contarPreenchidas(PerguntaForm pergunta) {
        int preenchidas = 0;
        for (String texto : pergunta.getAlternativas()) {
            if (!texto.trim().isEmpty()) {
                preenchidas++;
            }
        }
        return preenchidas;
    }

    private static Integer paraInteiro(String texto) {
        try {
            return Integer.parseInt(texto.trim());
        } catch (NumberFormatException e) {
            return null;
        }
    }
}
