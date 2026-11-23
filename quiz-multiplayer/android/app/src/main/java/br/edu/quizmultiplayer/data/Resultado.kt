package br.edu.quizmultiplayer.data

import br.edu.quizmultiplayer.data.remote.ErroResponse
import com.google.gson.Gson
import com.google.gson.JsonParseException
import java.io.IOException
import retrofit2.HttpException

/** Resultado de uma operação remota, sem exceções vazando para a interface. */
sealed interface Resultado<out T> {
    data class Sucesso<T>(val dados: T) : Resultado<T>
    data class Erro(val mensagem: String, val codigoHttp: Int? = null) : Resultado<Nothing>
}

/** Executa chamadas à API e traduz falhas HTTP e de rede em mensagens amigáveis. */
class ExecutorApi(private val gson: Gson) {

    suspend fun <T> executar(chamada: suspend () -> T): Resultado<T> = try {
        Resultado.Sucesso(chamada())
    } catch (e: HttpException) {
        Resultado.Erro(extrairMensagem(e), e.code())
    } catch (e: IOException) {
        Resultado.Erro("Não foi possível conectar ao servidor. Verifique a conexão e a URL da API.")
    } catch (e: JsonParseException) {
        Resultado.Erro("O servidor enviou uma resposta inesperada.")
    }

    private fun extrairMensagem(e: HttpException): String {
        val corpo = e.response()?.errorBody()?.string()
        val erro = runCatching { gson.fromJson(corpo, ErroResponse::class.java) }.getOrNull()
        val camposInvalidos = erro?.campos?.values?.joinToString("\n")
        return when {
            !camposInvalidos.isNullOrBlank() -> camposInvalidos
            !erro?.mensagem.isNullOrBlank() -> erro?.mensagem.orEmpty()
            else -> "Erro inesperado (HTTP ${e.code()})."
        }
    }
}
