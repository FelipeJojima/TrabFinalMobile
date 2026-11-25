package br.edu.quizmultiplayer.data.remote;

import androidx.annotation.NonNull;
import br.edu.quizmultiplayer.data.SessaoStorage;
import java.io.IOException;
import okhttp3.Interceptor;
import okhttp3.Request;
import okhttp3.Response;

/** Anexa o JWT do anfitrião em todas as requisições, exceto as de login e cadastro. */
public class AuthInterceptor implements Interceptor {

    private final SessaoStorage sessao;

    public AuthInterceptor(SessaoStorage sessao) {
        this.sessao = sessao;
    }

    @NonNull
    @Override
    public Response intercept(@NonNull Chain chain) throws IOException {
        Request requisicao = chain.request();
        String token = sessao.getTokenAnfitriao();
        boolean rotaDeAutenticacao = requisicao.url().encodedPath().startsWith("/api/auth/");
        if (token == null || rotaDeAutenticacao) {
            return chain.proceed(requisicao);
        }
        return chain.proceed(requisicao.newBuilder().header("Authorization", "Bearer " + token).build());
    }
}
