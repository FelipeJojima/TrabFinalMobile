package br.edu.quizmultiplayer.data.repository

import br.edu.quizmultiplayer.data.ExecutorApi
import br.edu.quizmultiplayer.data.Resultado
import br.edu.quizmultiplayer.data.remote.ImportarQuizRequest
import br.edu.quizmultiplayer.data.remote.QuizApi
import br.edu.quizmultiplayer.data.remote.QuizDetalhe
import br.edu.quizmultiplayer.data.remote.QuizRequest
import br.edu.quizmultiplayer.data.remote.QuizResumo
import retrofit2.HttpException

interface QuizRepository {
    suspend fun listar(): Resultado<List<QuizResumo>>
    suspend fun buscar(id: Long): Resultado<QuizDetalhe>
    suspend fun salvar(id: Long?, quiz: QuizRequest): Resultado<QuizDetalhe>
    suspend fun excluir(id: Long): Resultado<Unit>
    suspend fun duplicar(id: Long): Resultado<QuizDetalhe>
    suspend fun importar(titulo: String, quantidade: Int, dificuldade: String?): Resultado<QuizDetalhe>
}

class QuizRepositoryRemoto(private val api: QuizApi, private val executor: ExecutorApi) : QuizRepository {

    override suspend fun listar(): Resultado<List<QuizResumo>> = executor.executar { api.listarQuizzes() }

    override suspend fun buscar(id: Long): Resultado<QuizDetalhe> = executor.executar { api.buscarQuiz(id) }

    override suspend fun salvar(id: Long?, quiz: QuizRequest): Resultado<QuizDetalhe> = executor.executar {
        if (id == null) api.criarQuiz(quiz) else api.atualizarQuiz(id, quiz)
    }

    override suspend fun excluir(id: Long): Resultado<Unit> = executor.executar {
        val resposta = api.excluirQuiz(id)
        if (!resposta.isSuccessful) throw HttpException(resposta)
    }

    override suspend fun duplicar(id: Long): Resultado<QuizDetalhe> = executor.executar { api.duplicarQuiz(id) }

    override suspend fun importar(titulo: String, quantidade: Int, dificuldade: String?): Resultado<QuizDetalhe> =
        executor.executar { api.importarQuiz(ImportarQuizRequest(titulo.trim(), quantidade, dificuldade, null)) }
}
