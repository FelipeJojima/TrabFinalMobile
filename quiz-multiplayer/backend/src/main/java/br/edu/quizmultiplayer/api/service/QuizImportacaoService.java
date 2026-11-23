package br.edu.quizmultiplayer.api.service;

import br.edu.quizmultiplayer.api.dto.quiz.ImportarQuizRequest;
import br.edu.quizmultiplayer.api.dto.quiz.PerguntaRequest;
import br.edu.quizmultiplayer.api.dto.quiz.QuizDetalheResponse;
import br.edu.quizmultiplayer.api.dto.quiz.QuizRequest;
import br.edu.quizmultiplayer.api.exception.ServicoExternoException;
import jakarta.validation.ConstraintViolation;
import jakarta.validation.Validator;
import java.util.List;
import java.util.Set;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

/**
 * Busca perguntas externas e cria um quiz com elas. A chamada HTTP acontece fora da
 * transação de banco, que só é aberta depois em {@link QuizService#criar}.
 */
@Service
public class QuizImportacaoService {

    private static final Logger log = LoggerFactory.getLogger(QuizImportacaoService.class);

    private final OpenTriviaClient openTriviaClient;
    private final QuizService quizService;
    private final Validator validator;

    public QuizImportacaoService(OpenTriviaClient openTriviaClient, QuizService quizService, Validator validator) {
        this.openTriviaClient = openTriviaClient;
        this.quizService = quizService;
        this.validator = validator;
    }

    public QuizDetalheResponse importar(ImportarQuizRequest request, Long usuarioId) {
        List<PerguntaRequest> perguntas =
                openTriviaClient.buscarPerguntas(request.quantidade(), request.categoria(), request.dificuldade());
        QuizRequest quiz = new QuizRequest(request.titulo(), "Perguntas importadas do Open Trivia DB.", perguntas);
        validarDadosExternos(quiz);
        return quizService.criar(quiz, usuarioId);
    }

    /** Dados de terceiros passam pelas mesmas regras que os enviados pelo usuário. */
    private void validarDadosExternos(QuizRequest quiz) {
        Set<ConstraintViolation<QuizRequest>> violacoes = validator.validate(quiz);
        if (!violacoes.isEmpty()) {
            violacoes.forEach(v -> log.warn("Open Trivia DB: {} {}", v.getPropertyPath(), v.getMessage()));
            throw new ServicoExternoException("O Open Trivia DB retornou perguntas em um formato inesperado. Tente novamente.");
        }
    }
}
