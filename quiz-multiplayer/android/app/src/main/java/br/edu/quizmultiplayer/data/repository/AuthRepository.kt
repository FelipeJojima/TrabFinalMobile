package br.edu.quizmultiplayer.data.repository

import br.edu.quizmultiplayer.data.ExecutorApi
import br.edu.quizmultiplayer.data.Resultado
import br.edu.quizmultiplayer.data.SessaoStorage
import br.edu.quizmultiplayer.data.remote.LoginRequest
import br.edu.quizmultiplayer.data.remote.QuizApi
import br.edu.quizmultiplayer.data.remote.RegistroRequest
import br.edu.quizmultiplayer.data.remote.TokenResponse

interface AuthRepository {
    suspend fun entrar(email: String, senha: String): Resultado<TokenResponse>
    suspend fun cadastrar(nome: String, email: String, senha: String): Resultado<TokenResponse>
    fun sair()
}

class AuthRepositoryRemoto(
    private val api: QuizApi,
    private val executor: ExecutorApi,
    private val sessao: SessaoStorage,
) : AuthRepository {

    override suspend fun entrar(email: String, senha: String): Resultado<TokenResponse> =
        executor.executar { api.login(LoginRequest(email.trim(), senha)) }.also(::guardarSessao)

    override suspend fun cadastrar(nome: String, email: String, senha: String): Resultado<TokenResponse> =
        executor.executar { api.registrar(RegistroRequest(nome.trim(), email.trim(), senha)) }.also(::guardarSessao)

    override fun sair() = sessao.encerrarSessaoAnfitriao()

    private fun guardarSessao(resultado: Resultado<TokenResponse>) {
        if (resultado is Resultado.Sucesso) {
            sessao.salvarAnfitriao(resultado.dados.token, resultado.dados.nome)
        }
    }
}
