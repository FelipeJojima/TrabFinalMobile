package br.edu.quizmultiplayer.api.service;

import br.edu.quizmultiplayer.api.domain.Alternativa;
import br.edu.quizmultiplayer.api.domain.Pergunta;
import br.edu.quizmultiplayer.api.domain.Quiz;
import br.edu.quizmultiplayer.api.dto.quiz.AlternativaRequest;
import br.edu.quizmultiplayer.api.dto.quiz.AlternativaResponse;
import br.edu.quizmultiplayer.api.dto.quiz.PerguntaRequest;
import br.edu.quizmultiplayer.api.dto.quiz.PerguntaResponse;
import br.edu.quizmultiplayer.api.dto.quiz.QuizDetalheResponse;
import java.util.List;

/** Conversões entre entidades e DTOs de quiz. */
final class QuizMapper {

    private QuizMapper() {
    }

    static QuizDetalheResponse paraDetalhe(Quiz quiz) {
        List<PerguntaResponse> perguntas = quiz.getPerguntas().stream().map(QuizMapper::paraResponse).toList();
        return new QuizDetalheResponse(quiz.getId(), quiz.getTitulo(), quiz.getDescricao(), perguntas);
    }

    static Pergunta paraEntidade(PerguntaRequest request) {
        Pergunta pergunta = new Pergunta(request.enunciado().trim(), request.tempoLimiteSegundos());
        for (AlternativaRequest alternativa : request.alternativas()) {
            pergunta.adicionarAlternativa(new Alternativa(alternativa.texto().trim(), alternativa.correta()));
        }
        return pergunta;
    }

    static Pergunta copiar(Pergunta original) {
        Pergunta copia = new Pergunta(original.getEnunciado(), original.getTempoLimiteSegundos());
        original.getAlternativas()
                .forEach(a -> copia.adicionarAlternativa(new Alternativa(a.getTexto(), a.isCorreta())));
        return copia;
    }

    private static PerguntaResponse paraResponse(Pergunta pergunta) {
        List<AlternativaResponse> alternativas = pergunta.getAlternativas().stream()
                .map(a -> new AlternativaResponse(a.getId(), a.getTexto(), a.isCorreta()))
                .toList();
        return new PerguntaResponse(pergunta.getId(), pergunta.getEnunciado(),
                pergunta.getTempoLimiteSegundos(), pergunta.getOrdem(), alternativas);
    }
}
