package br.edu.quizmultiplayer.ui.editor;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

import br.edu.quizmultiplayer.data.remote.modelo.AlternativaDetalhe;
import br.edu.quizmultiplayer.data.remote.modelo.AlternativaRequest;
import br.edu.quizmultiplayer.data.remote.modelo.PerguntaDetalhe;
import br.edu.quizmultiplayer.data.remote.modelo.QuizDetalhe;
import br.edu.quizmultiplayer.data.remote.modelo.QuizRequest;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.concurrent.atomic.AtomicLong;
import org.junit.Test;

public class QuizFormularioTest {

    private static PerguntaForm perguntaValida() {
        return new PerguntaForm(1, "Quanto é 2 + 2?", "20", Arrays.asList("3", "4", "", ""), 1);
    }

    @Test
    public void formularioCompletoEhValido() {
        assertNull(QuizFormulario.validar("Matemática", Collections.singletonList(perguntaValida())));
    }

    @Test
    public void exigeTitulo() {
        assertEquals("Informe o título do quiz.",
                QuizFormulario.validar(" ", Collections.singletonList(perguntaValida())));
    }

    @Test
    public void rejeitaTempoForaDaFaixa() {
        PerguntaForm pergunta = perguntaValida();
        pergunta.setTempo("300");
        assertTrue(QuizFormulario.validar("Quiz", Collections.singletonList(pergunta)).contains("tempo"));
    }

    @Test
    public void rejeitaAlternativaCorretaVazia() {
        PerguntaForm pergunta = perguntaValida();
        pergunta.setIndiceCorreta(2);
        assertTrue(QuizFormulario.validar("Quiz", Collections.singletonList(pergunta)).contains("correta"));
    }

    @Test
    public void exigeAoMenosDuasAlternativas() {
        PerguntaForm pergunta = perguntaValida();
        pergunta.setAlternativa(0, "");
        assertTrue(QuizFormulario.validar("Quiz", Collections.singletonList(pergunta)).contains("duas alternativas"));
    }

    @Test
    public void descartaAlternativasVaziasEPreservaACorreta() {
        QuizRequest requisicao = QuizFormulario.paraRequest(" Quiz ", "", Collections.singletonList(perguntaValida()));
        List<AlternativaRequest> alternativas = requisicao.getPerguntas().get(0).getAlternativas();

        assertEquals("Quiz", requisicao.getTitulo());
        assertNull(requisicao.getDescricao());
        assertEquals(2, alternativas.size());
        assertEquals("4", alternativas.get(1).getTexto());
        assertTrue(alternativas.get(1).isCorreta());
    }

    @Test
    public void converteQuizDaApiCompletandoQuatroCampos() {
        QuizDetalhe quiz = new QuizDetalhe(1, "Q", null, Collections.singletonList(
                new PerguntaDetalhe(10, "P?", 15, 0, Arrays.asList(
                        new AlternativaDetalhe(100, "Sim", false),
                        new AlternativaDetalhe(101, "Não", true)))));
        AtomicLong chaves = new AtomicLong();

        PerguntaForm formulario = QuizFormulario.paraFormulario(quiz, chaves::getAndIncrement).get(0);

        assertEquals(Arrays.asList("Sim", "Não", "", ""), formulario.getAlternativas());
        assertEquals(1, formulario.getIndiceCorreta());
        assertEquals("15", formulario.getTempo());
    }
}
