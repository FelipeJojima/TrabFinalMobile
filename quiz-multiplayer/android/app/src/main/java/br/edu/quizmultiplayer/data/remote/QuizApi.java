package br.edu.quizmultiplayer.data.remote;

import br.edu.quizmultiplayer.data.remote.modelo.CriarSalaRequest;
import br.edu.quizmultiplayer.data.remote.modelo.EntrarSalaRequest;
import br.edu.quizmultiplayer.data.remote.modelo.EntrarSalaResponse;
import br.edu.quizmultiplayer.data.remote.modelo.EstadoSala;
import br.edu.quizmultiplayer.data.remote.modelo.JogadorResumo;
import br.edu.quizmultiplayer.data.remote.modelo.LoginRequest;
import br.edu.quizmultiplayer.data.remote.modelo.QuizDetalhe;
import br.edu.quizmultiplayer.data.remote.modelo.QuizRequest;
import br.edu.quizmultiplayer.data.remote.modelo.QuizResumo;
import br.edu.quizmultiplayer.data.remote.modelo.RegistroRequest;
import br.edu.quizmultiplayer.data.remote.modelo.ResponderRequest;
import br.edu.quizmultiplayer.data.remote.modelo.RespostaRegistrada;
import br.edu.quizmultiplayer.data.remote.modelo.SalaCriada;
import br.edu.quizmultiplayer.data.remote.modelo.TokenResponse;
import java.util.List;
import retrofit2.Call;
import retrofit2.http.Body;
import retrofit2.http.DELETE;
import retrofit2.http.GET;
import retrofit2.http.Header;
import retrofit2.http.POST;
import retrofit2.http.PUT;
import retrofit2.http.Path;

/** Contrato REST consumido pelo app (ver Swagger em /swagger-ui.html). */
public interface QuizApi {

    String CABECALHO_JOGADOR = "X-Jogador-Token";

    // Autenticação
    @POST("api/auth/registro")
    Call<TokenResponse> registrar(@Body RegistroRequest corpo);

    @POST("api/auth/login")
    Call<TokenResponse> login(@Body LoginRequest corpo);

    // Quizzes do anfitrião (o JWT é adicionado pelo AuthInterceptor)
    @GET("api/quizzes")
    Call<List<QuizResumo>> listarQuizzes();

    @GET("api/quizzes/{id}")
    Call<QuizDetalhe> buscarQuiz(@Path("id") long id);

    @POST("api/quizzes")
    Call<QuizDetalhe> criarQuiz(@Body QuizRequest corpo);

    @PUT("api/quizzes/{id}")
    Call<QuizDetalhe> atualizarQuiz(@Path("id") long id, @Body QuizRequest corpo);

    @DELETE("api/quizzes/{id}")
    Call<Void> excluirQuiz(@Path("id") long id);

    // Salas e partida
    @POST("api/salas")
    Call<SalaCriada> criarSala(@Body CriarSalaRequest corpo);

    @POST("api/salas/{codigo}/jogadores")
    Call<EntrarSalaResponse> entrarSala(@Path("codigo") String codigo, @Body EntrarSalaRequest corpo);

    @POST("api/salas/{codigo}/iniciar")
    Call<EstadoSala> iniciarPartida(@Path("codigo") String codigo);

    @POST("api/salas/{codigo}/encerrar-pergunta")
    Call<EstadoSala> encerrarPergunta(@Path("codigo") String codigo);

    /** O cabeçalho é omitido quando o token é nulo (consulta do anfitrião). */
    @GET("api/salas/{codigo}/estado")
    Call<EstadoSala> obterEstado(@Path("codigo") String codigo, @Header(CABECALHO_JOGADOR) String tokenJogador);

    @POST("api/salas/{codigo}/respostas")
    Call<RespostaRegistrada> responder(@Path("codigo") String codigo,
                                       @Header(CABECALHO_JOGADOR) String tokenJogador,
                                       @Body ResponderRequest corpo);

    @GET("api/salas/{codigo}/ranking")
    Call<List<JogadorResumo>> ranking(@Path("codigo") String codigo);
}
