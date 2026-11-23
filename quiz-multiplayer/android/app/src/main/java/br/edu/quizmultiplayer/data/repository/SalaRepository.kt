package br.edu.quizmultiplayer.data.repository

import br.edu.quizmultiplayer.data.ExecutorApi
import br.edu.quizmultiplayer.data.Resultado
import br.edu.quizmultiplayer.data.SessaoStorage
import br.edu.quizmultiplayer.data.remote.CriarSalaRequest
import br.edu.quizmultiplayer.data.remote.EntrarSalaRequest
import br.edu.quizmultiplayer.data.remote.EntrarSalaResponse
import br.edu.quizmultiplayer.data.remote.EstadoSala
import br.edu.quizmultiplayer.data.remote.JogadorResumo
import br.edu.quizmultiplayer.data.remote.QuizApi
import br.edu.quizmultiplayer.data.remote.ResponderRequest
import br.edu.quizmultiplayer.data.remote.RespostaRegistrada
import br.edu.quizmultiplayer.data.remote.SalaCriada

/** Contrato usado pelos ViewModels; a interface permite substituí-lo por um falso nos testes. */
interface SalaRepository {
    suspend fun criar(quizId: Long): Resultado<SalaCriada>
    suspend fun entrar(codigo: String, apelido: String): Resultado<EntrarSalaResponse>
    suspend fun obterEstado(codigo: String, comoJogador: Boolean): Resultado<EstadoSala>
    suspend fun iniciar(codigo: String): Resultado<EstadoSala>
    suspend fun avancar(codigo: String, versaoVista: Long): Resultado<EstadoSala>
    suspend fun encerrar(codigo: String): Resultado<EstadoSala>
    suspend fun responder(codigo: String, alternativaId: Long): Resultado<RespostaRegistrada>
    suspend fun ranking(codigo: String): Resultado<List<JogadorResumo>>
}

class SalaRepositoryRemoto(
    private val api: QuizApi,
    private val executor: ExecutorApi,
    private val sessao: SessaoStorage,
) : SalaRepository {

    override suspend fun criar(quizId: Long): Resultado<SalaCriada> =
        executor.executar { api.criarSala(CriarSalaRequest(quizId)) }

    override suspend fun entrar(codigo: String, apelido: String): Resultado<EntrarSalaResponse> {
        val codigoNormalizado = codigo.trim().uppercase()
        return executor.executar { api.entrarSala(codigoNormalizado, EntrarSalaRequest(apelido.trim())) }
            .also { resultado ->
                if (resultado is Resultado.Sucesso) {
                    sessao.salvarJogador(resultado.dados.codigo, resultado.dados.token, resultado.dados.apelido)
                }
            }
    }

    override suspend fun obterEstado(codigo: String, comoJogador: Boolean): Resultado<EstadoSala> =
        executor.executar { api.obterEstado(codigo, if (comoJogador) sessao.tokenJogador(codigo) else null) }

    override suspend fun iniciar(codigo: String): Resultado<EstadoSala> =
        executor.executar { api.iniciarPartida(codigo) }

    override suspend fun avancar(codigo: String, versaoVista: Long): Resultado<EstadoSala> =
        executor.executar { api.avancar(codigo, versaoVista) }

    override suspend fun encerrar(codigo: String): Resultado<EstadoSala> =
        executor.executar { api.encerrarPartida(codigo) }

    override suspend fun responder(codigo: String, alternativaId: Long): Resultado<RespostaRegistrada> {
        val token = sessao.tokenJogador(codigo) ?: return Resultado.Erro("Sessão de jogador não encontrada.")
        return executor.executar { api.responder(codigo, token, ResponderRequest(alternativaId)) }
    }

    override suspend fun ranking(codigo: String): Resultado<List<JogadorResumo>> =
        executor.executar { api.ranking(codigo) }
}
