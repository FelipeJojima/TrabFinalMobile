package br.edu.quizmultiplayer.data.remote

import retrofit2.Response
import retrofit2.http.Body
import retrofit2.http.DELETE
import retrofit2.http.GET
import retrofit2.http.Header
import retrofit2.http.POST
import retrofit2.http.PUT
import retrofit2.http.Path
import retrofit2.http.Query

/** Contrato REST consumido pelo app (ver Swagger em /swagger-ui.html). */
interface QuizApi {

    // Autenticação
    @POST("api/auth/registro")
    suspend fun registrar(@Body corpo: RegistroRequest): TokenResponse

    @POST("api/auth/login")
    suspend fun login(@Body corpo: LoginRequest): TokenResponse

    // Quizzes do anfitrião (JWT adicionado pelo AuthInterceptor)
    @GET("api/quizzes")
    suspend fun listarQuizzes(): List<QuizResumo>

    @GET("api/quizzes/{id}")
    suspend fun buscarQuiz(@Path("id") id: Long): QuizDetalhe

    @POST("api/quizzes")
    suspend fun criarQuiz(@Body corpo: QuizRequest): QuizDetalhe

    @PUT("api/quizzes/{id}")
    suspend fun atualizarQuiz(@Path("id") id: Long, @Body corpo: QuizRequest): QuizDetalhe

    @DELETE("api/quizzes/{id}")
    suspend fun excluirQuiz(@Path("id") id: Long): Response<Unit>

    @POST("api/quizzes/{id}/duplicar")
    suspend fun duplicarQuiz(@Path("id") id: Long): QuizDetalhe

    @POST("api/quizzes/importar")
    suspend fun importarQuiz(@Body corpo: ImportarQuizRequest): QuizDetalhe

    // Salas e partida
    @POST("api/salas")
    suspend fun criarSala(@Body corpo: CriarSalaRequest): SalaCriada

    @POST("api/salas/{codigo}/jogadores")
    suspend fun entrarSala(@Path("codigo") codigo: String, @Body corpo: EntrarSalaRequest): EntrarSalaResponse

    @POST("api/salas/{codigo}/iniciar")
    suspend fun iniciarPartida(@Path("codigo") codigo: String): EstadoSala

    @POST("api/salas/{codigo}/proxima")
    suspend fun avancar(@Path("codigo") codigo: String, @Query("versao") versao: Long): EstadoSala

    @POST("api/salas/{codigo}/encerrar")
    suspend fun encerrarPartida(@Path("codigo") codigo: String): EstadoSala

    @GET("api/salas/{codigo}/estado")
    suspend fun obterEstado(
        @Path("codigo") codigo: String,
        @Header(CABECALHO_JOGADOR) tokenJogador: String?,
    ): EstadoSala

    @POST("api/salas/{codigo}/respostas")
    suspend fun responder(
        @Path("codigo") codigo: String,
        @Header(CABECALHO_JOGADOR) tokenJogador: String,
        @Body corpo: ResponderRequest,
    ): RespostaRegistrada

    @GET("api/salas/{codigo}/ranking")
    suspend fun ranking(@Path("codigo") codigo: String): List<JogadorResumo>

    companion object {
        const val CABECALHO_JOGADOR = "X-Jogador-Token"
    }
}
