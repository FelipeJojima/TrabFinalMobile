package br.edu.quizmultiplayer.di;

import android.content.Context;
import br.edu.quizmultiplayer.BuildConfig;
import br.edu.quizmultiplayer.data.ExecutorApi;
import br.edu.quizmultiplayer.data.SessaoStorage;
import br.edu.quizmultiplayer.data.remote.AuthInterceptor;
import br.edu.quizmultiplayer.data.remote.QuizApi;
import br.edu.quizmultiplayer.data.repository.AuthRepository;
import br.edu.quizmultiplayer.data.repository.QuizRepository;
import br.edu.quizmultiplayer.data.repository.SalaRepository;
import com.google.gson.Gson;
import java.util.concurrent.TimeUnit;
import okhttp3.OkHttpClient;
import okhttp3.logging.HttpLoggingInterceptor;
import retrofit2.Retrofit;
import retrofit2.converter.gson.GsonConverterFactory;

/** Injeção de dependências manual: cria uma única vez cada objeto compartilhado do app. */
public class AppContainer {

    private final SessaoStorage sessao;
    private final AuthRepository authRepository;
    private final QuizRepository quizRepository;
    private final SalaRepository salaRepository;

    public AppContainer(Context context) {
        sessao = new SessaoStorage(context);
        Gson gson = new Gson();

        HttpLoggingInterceptor log = new HttpLoggingInterceptor();
        log.setLevel(BuildConfig.DEBUG ? HttpLoggingInterceptor.Level.BASIC : HttpLoggingInterceptor.Level.NONE);

        OkHttpClient httpClient = new OkHttpClient.Builder()
                .addInterceptor(new AuthInterceptor(sessao))
                .addInterceptor(log)
                .connectTimeout(10, TimeUnit.SECONDS)
                .readTimeout(20, TimeUnit.SECONDS)
                .build();

        QuizApi api = new Retrofit.Builder()
                .baseUrl(BuildConfig.API_BASE_URL)
                .client(httpClient)
                .addConverterFactory(GsonConverterFactory.create(gson))
                .build()
                .create(QuizApi.class);

        ExecutorApi executor = new ExecutorApi(gson);
        authRepository = new AuthRepository(api, executor, sessao);
        quizRepository = new QuizRepository(api, executor);
        salaRepository = new SalaRepository(api, executor, sessao);
    }

    public SessaoStorage getSessao() { return sessao; }
    public AuthRepository getAuthRepository() { return authRepository; }
    public QuizRepository getQuizRepository() { return quizRepository; }
    public SalaRepository getSalaRepository() { return salaRepository; }
}
