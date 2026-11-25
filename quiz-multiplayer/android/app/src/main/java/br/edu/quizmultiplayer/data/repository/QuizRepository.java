package br.edu.quizmultiplayer.data.repository;

import br.edu.quizmultiplayer.data.ExecutorApi;
import br.edu.quizmultiplayer.data.RetornoApi;
import br.edu.quizmultiplayer.data.remote.QuizApi;
import br.edu.quizmultiplayer.data.remote.modelo.QuizDetalhe;
import br.edu.quizmultiplayer.data.remote.modelo.QuizRequest;
import br.edu.quizmultiplayer.data.remote.modelo.QuizResumo;
import java.util.List;

/** Operações sobre os quizzes do anfitrião. */
public class QuizRepository {

    private final QuizApi api;
    private final ExecutorApi executor;

    public QuizRepository(QuizApi api, ExecutorApi executor) {
        this.api = api;
        this.executor = executor;
    }

    public void listar(RetornoApi<List<QuizResumo>> retorno) {
        executor.executar(api.listarQuizzes(), retorno);
    }

    public void buscar(long id, RetornoApi<QuizDetalhe> retorno) {
        executor.executar(api.buscarQuiz(id), retorno);
    }

    /** Cria um quiz quando id é nulo; caso contrário, atualiza o existente. */
    public void salvar(Long id, QuizRequest quiz, RetornoApi<QuizDetalhe> retorno) {
        executor.executar(id == null ? api.criarQuiz(quiz) : api.atualizarQuiz(id, quiz), retorno);
    }

    public void excluir(long id, RetornoApi<Void> retorno) {
        executor.executar(api.excluirQuiz(id), retorno);
    }
}
