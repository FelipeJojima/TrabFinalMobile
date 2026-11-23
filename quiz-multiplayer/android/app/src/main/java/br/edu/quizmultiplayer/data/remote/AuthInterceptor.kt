package br.edu.quizmultiplayer.data.remote

import br.edu.quizmultiplayer.data.SessaoStorage
import okhttp3.Interceptor
import okhttp3.Response

/** Anexa o JWT do anfitrião em todas as requisições, exceto as de login/cadastro. */
class AuthInterceptor(private val sessao: SessaoStorage) : Interceptor {

    override fun intercept(chain: Interceptor.Chain): Response {
        val requisicao = chain.request()
        val token = sessao.tokenAnfitriao
        val rotaDeAutenticacao = requisicao.url.encodedPath.startsWith("/api/auth/")
        if (token == null || rotaDeAutenticacao) {
            return chain.proceed(requisicao)
        }
        return chain.proceed(
            requisicao.newBuilder().header("Authorization", "Bearer $token").build(),
        )
    }
}
