package br.edu.quizmultiplayer.ui.partida

import android.os.SystemClock
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.createSavedStateHandle
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import br.edu.quizmultiplayer.data.Resultado
import br.edu.quizmultiplayer.data.remote.EstadoSala
import br.edu.quizmultiplayer.data.remote.JogadorResumo
import br.edu.quizmultiplayer.data.remote.StatusSala
import br.edu.quizmultiplayer.data.repository.SalaRepository
import br.edu.quizmultiplayer.ui.appContainer
import br.edu.quizmultiplayer.ui.navigation.Papel
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

data class PartidaUiState(
    val codigo: String,
    val papel: Papel,
    val estado: EstadoSala? = null,
    /** Momento (relógio monotônico) em que o estado chegou; base para a contagem regressiva local. */
    val recebidoEmMs: Long = 0,
    /** Alternativa enviada, mostrada imediatamente antes da confirmação do servidor. */
    val alternativaEnviadaId: Long? = null,
    val rankingFinal: List<JogadorResumo> = emptyList(),
    val erroConexao: String? = null,
    val mensagem: String? = null,
    val acaoEmAndamento: Boolean = false,
    /** Evita repetir o som de resultado quando a tela é recriada (ex.: ao girar o aparelho). */
    val ultimaPerguntaSonorizada: Long? = null,
)

/**
 * Mantém a tela sincronizada com o servidor por polling: consulta o estado da sala a cada
 * segundo enquanto a tela está visível. O servidor é quem decide o andamento do jogo.
 */
class PartidaViewModel(
    savedStateHandle: SavedStateHandle,
    private val repository: SalaRepository,
    private val relogio: () -> Long = SystemClock::elapsedRealtime,
) : ViewModel() {

    private val codigo: String = checkNotNull(savedStateHandle["codigo"])
    private val papel: Papel = Papel.valueOf(checkNotNull(savedStateHandle["papel"]))

    private val _ui = MutableStateFlow(PartidaUiState(codigo = codigo, papel = papel))
    val ui: StateFlow<PartidaUiState> = _ui.asStateFlow()

    private var polling: Job? = null

    /** Quando a tela saiu de cena com a partida em andamento, e em que pergunta ela estava. */
    private var ausenteDesdeMs: Long? = null
    private var perguntaAoSair: Int = 0

    fun iniciarAtualizacao() {
        if (polling?.isActive == true) return
        polling = viewModelScope.launch {
            atualizarEstado()
            avisarSeEsteveAusente()
            while (isActive) {
                if (_ui.value.estado?.status == StatusSala.FINALIZADA) {
                    carregarRankingFinal()
                    break
                }
                delay(INTERVALO_POLLING_MS)
                atualizarEstado()
            }
        }
    }

    fun pararAtualizacao() {
        polling?.cancel()
        polling = null
        val estado = _ui.value.estado
        if (papel == Papel.JOGADOR && estado != null && estado.status != StatusSala.FINALIZADA) {
            ausenteDesdeMs = relogio()
            perguntaAoSair = estado.numeroPerguntaAtual
        }
    }

    /**
     * Com o app em segundo plano o polling para, e o servidor deixa de contar com o jogador
     * depois de alguns segundos. Ao voltar, explica o que aconteceu para não parecer um erro.
     * Ausências curtas (como girar a tela) não geram aviso.
     */
    private fun avisarSeEsteveAusente() {
        val desde = ausenteDesdeMs ?: return
        ausenteDesdeMs = null
        val estado = _ui.value.estado ?: return
        val perguntasAvancadas = estado.numeroPerguntaAtual - perguntaAoSair
        val aviso = when {
            estado.status == StatusSala.FINALIZADA ->
                "A partida terminou enquanto você esteve fora."
            perguntasAvancadas > 0 ->
                "Você esteve fora e a partida avançou $perguntasAvancadas pergunta(s). Mantenha o app aberto para não perder as próximas."
            relogio() - desde > LIMITE_AUSENCIA_MS ->
                "Você ficou ausente por um tempo. Mantenha o app aberto para não perder perguntas."
            else -> null
        }
        if (aviso != null) {
            _ui.update { it.copy(mensagem = aviso) }
        }
    }

    fun responder(alternativaId: Long) {
        val atual = _ui.value
        val estado = atual.estado ?: return
        val podeResponder = papel == Papel.JOGADOR &&
            estado.status == StatusSala.PERGUNTA_ATIVA &&
            estado.minhaResposta == null &&
            atual.alternativaEnviadaId == null
        if (!podeResponder) return

        _ui.update { it.copy(alternativaEnviadaId = alternativaId) }
        viewModelScope.launch {
            when (val resultado = repository.responder(codigo, alternativaId)) {
                is Resultado.Sucesso -> atualizarEstado()
                is Resultado.Erro -> _ui.update {
                    // 409 = já respondida: mantém a escolha. Outros erros liberam nova tentativa.
                    val manterEscolha = resultado.codigoHttp == HTTP_CONFLITO
                    it.copy(
                        mensagem = resultado.mensagem,
                        alternativaEnviadaId = if (manterEscolha) it.alternativaEnviadaId else null,
                    )
                }
            }
        }
    }

    fun iniciarPartida() = acaoDoAnfitriao { repository.iniciar(codigo) }

    fun avancar() {
        val versao = _ui.value.estado?.versao ?: return
        acaoDoAnfitriao { repository.avancar(codigo, versao) }
    }

    fun encerrarPartida() = acaoDoAnfitriao { repository.encerrar(codigo) }

    fun somTocado(perguntaId: Long) = _ui.update { it.copy(ultimaPerguntaSonorizada = perguntaId) }

    fun mensagemExibida() = _ui.update { it.copy(mensagem = null) }

    private fun acaoDoAnfitriao(acao: suspend () -> Resultado<EstadoSala>) {
        if (papel != Papel.ANFITRIAO || _ui.value.acaoEmAndamento) return
        viewModelScope.launch {
            _ui.update { it.copy(acaoEmAndamento = true) }
            when (val resultado = acao()) {
                is Resultado.Sucesso -> aplicarEstado(resultado.dados)
                is Resultado.Erro -> {
                    _ui.update { it.copy(mensagem = resultado.mensagem) }
                    atualizarEstado()
                }
            }
            _ui.update { it.copy(acaoEmAndamento = false) }
            if (_ui.value.estado?.status == StatusSala.FINALIZADA) carregarRankingFinal()
        }
    }

    private suspend fun atualizarEstado() {
        when (val resultado = repository.obterEstado(codigo, comoJogador = papel == Papel.JOGADOR)) {
            is Resultado.Sucesso -> aplicarEstado(resultado.dados)
            is Resultado.Erro -> _ui.update { it.copy(erroConexao = resultado.mensagem) }
        }
    }

    private fun aplicarEstado(novo: EstadoSala) = _ui.update { atual ->
        val mudouDePergunta = atual.estado?.pergunta?.id != novo.pergunta?.id
        atual.copy(
            estado = novo,
            recebidoEmMs = relogio(),
            erroConexao = null,
            alternativaEnviadaId = if (mudouDePergunta) null else atual.alternativaEnviadaId,
        )
    }

    private suspend fun carregarRankingFinal() {
        val resultado = repository.ranking(codigo)
        if (resultado is Resultado.Sucesso) {
            _ui.update { it.copy(rankingFinal = resultado.dados) }
        }
    }

    companion object {
        const val INTERVALO_POLLING_MS = 1_000L

        /** Mesmo intervalo que o servidor usa para considerar um jogador desconectado. */
        const val LIMITE_AUSENCIA_MS = 10_000L
        private const val HTTP_CONFLITO = 409

        val Factory = viewModelFactory {
            initializer { PartidaViewModel(createSavedStateHandle(), appContainer().salaRepository) }
        }
    }
}
