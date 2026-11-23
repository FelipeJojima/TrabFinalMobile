package br.edu.quizmultiplayer.di

import android.content.Context
import br.edu.quizmultiplayer.BuildConfig
import br.edu.quizmultiplayer.data.ExecutorApi
import br.edu.quizmultiplayer.data.SessaoStorage
import br.edu.quizmultiplayer.data.remote.AuthInterceptor
import br.edu.quizmultiplayer.data.remote.QuizApi
import br.edu.quizmultiplayer.data.repository.AuthRepository
import br.edu.quizmultiplayer.data.repository.AuthRepositoryRemoto
import br.edu.quizmultiplayer.data.repository.QuizRepository
import br.edu.quizmultiplayer.data.repository.QuizRepositoryRemoto
import br.edu.quizmultiplayer.data.repository.SalaRepository
import br.edu.quizmultiplayer.data.repository.SalaRepositoryRemoto
import com.google.gson.Gson
import java.util.concurrent.TimeUnit
import okhttp3.OkHttpClient
import okhttp3.logging.HttpLoggingInterceptor
import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory

/** Injeção de dependências manual: cria uma única vez cada objeto compartilhado do app. */
class AppContainer(context: Context) {

    val sessao = SessaoStorage(context)

    private val gson = Gson()

    private val httpClient = OkHttpClient.Builder()
        .addInterceptor(AuthInterceptor(sessao))
        .addInterceptor(
            HttpLoggingInterceptor().apply {
                level = if (BuildConfig.DEBUG) HttpLoggingInterceptor.Level.BASIC else HttpLoggingInterceptor.Level.NONE
            },
        )
        .connectTimeout(10, TimeUnit.SECONDS)
        .readTimeout(20, TimeUnit.SECONDS)
        .build()

    private val api: QuizApi = Retrofit.Builder()
        .baseUrl(BuildConfig.API_BASE_URL)
        .client(httpClient)
        .addConverterFactory(GsonConverterFactory.create(gson))
        .build()
        .create(QuizApi::class.java)

    private val executor = ExecutorApi(gson)

    val authRepository: AuthRepository = AuthRepositoryRemoto(api, executor, sessao)
    val quizRepository: QuizRepository = QuizRepositoryRemoto(api, executor)
    val salaRepository: SalaRepository = SalaRepositoryRemoto(api, executor, sessao)
}
