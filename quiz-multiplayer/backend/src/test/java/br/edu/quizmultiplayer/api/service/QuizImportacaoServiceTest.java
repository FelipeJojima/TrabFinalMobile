package br.edu.quizmultiplayer.api.service;

import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import br.edu.quizmultiplayer.api.dto.quiz.AlternativaRequest;
import br.edu.quizmultiplayer.api.dto.quiz.ImportarQuizRequest;
import br.edu.quizmultiplayer.api.dto.quiz.PerguntaRequest;
import br.edu.quizmultiplayer.api.dto.quiz.QuizRequest;
import br.edu.quizmultiplayer.api.exception.ServicoExternoException;
import jakarta.validation.Validation;
import java.util.List;
import org.junit.jupiter.api.Test;

class QuizImportacaoServiceTest {

    private final OpenTriviaClient openTrivia = mock(OpenTriviaClient.class);
    private final QuizService quizService = mock(QuizService.class);
    private final QuizImportacaoService service = new QuizImportacaoService(
            openTrivia, quizService, Validation.buildDefaultValidatorFactory().getValidator());

    @Test
    void perguntaExternaInvalidaNaoChegaAoBanco() {
        PerguntaRequest comAlternativaVazia = new PerguntaRequest("Pergunta?", 20, List.of(
                new AlternativaRequest(" ", true),
                new AlternativaRequest("Outra", false)));
        when(openTrivia.buscarPerguntas(anyInt(), any(), any())).thenReturn(List.of(comAlternativaVazia));

        assertThatThrownBy(() -> service.importar(new ImportarQuizRequest("Importado", 1, null, null), 1L))
                .isInstanceOf(ServicoExternoException.class);
        verify(quizService, never()).criar(any(QuizRequest.class), anyLong());
    }

    @Test
    void perguntaExternaValidaEhSalva() {
        PerguntaRequest valida = new PerguntaRequest("Pergunta?", 20, List.of(
                new AlternativaRequest("Certa", true),
                new AlternativaRequest("Errada", false)));
        when(openTrivia.buscarPerguntas(anyInt(), any(), any())).thenReturn(List.of(valida));

        service.importar(new ImportarQuizRequest("Importado", 1, null, null), 1L);

        verify(quizService).criar(any(QuizRequest.class), anyLong());
    }
}
