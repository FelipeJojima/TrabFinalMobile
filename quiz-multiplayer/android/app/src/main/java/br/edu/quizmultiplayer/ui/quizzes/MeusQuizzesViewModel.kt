package br.edu.quizmultiplayer.ui.quizzes

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import br.edu.quizmultiplayer.data.Resultado
import br.edu.quizmultiplayer.data.remote.QuizResumo
import br.edu.quizmultiplayer.data.repository.AuthRepository
import br.edu.quizmultiplayer.data.repository.QuizRepository
import br.edu.quizmultiplayer.data.repository.SalaRepository
import br.edu.quizmultiplayer.ui.appContainer
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class MeusQuizzesUiState(
    val carregando: Boolean = true,
    val quizzes: List<QuizResumo> = emptyList(),
    val erroCarregamento: String? = null,
    val mensagem: String? = null,
    val processando: Boolean = false,
    val salaAberta: String? = null,
    val sessaoExpirada: Boolean = false,
)

class MeusQuizzesViewModel(
    private val quizRepository: QuizRepository,
    private val salaRepository: SalaRepository,
    private val authRepository: AuthRepository,
) : ViewModel() {

    private val _ui = MutableStateFlow(MeusQuizzesUiState())
    val ui: StateFlow<MeusQuizzesUiState> = _ui.asStateFlow()

    fun carregar() {
        viewModelScope.launch {
            _ui.update { it.copy(carregando = it.quizzes.isEmpty(), erroCarregamento = null) }
            when (val resultado = quizRepository.listar()) {
                is Resultado.Sucesso -> _ui.update { it.copy(carregando = false, quizzes = resultado.dados) }
                is Resultado.Erro -> {
                    tratarErro(resultado)
                    _ui.update { it.copy(carregando = false, erroCarregamento = resultado.mensagem) }
                }
            }
        }
    }

    fun abrirSala(quizId: Long) = executar {
        when (val resultado = salaRepository.criar(quizId)) {
            is Resultado.Sucesso -> _ui.update { it.copy(salaAberta = resultado.dados.codigo) }
            is Resultado.Erro -> tratarErro(resultado)
        }
    }

    fun duplicar(quizId: Long) = executar {
        when (val resultado = quizRepository.duplicar(quizId)) {
            is Resultado.Sucesso -> { _ui.update { it.copy(mensagem = "Cópia criada.") }; carregar() }
            is Resultado.Erro -> tratarErro(resultado)
        }
    }

    fun excluir(quizId: Long) = executar {
        when (val resultado = quizRepository.excluir(quizId)) {
            is Resultado.Sucesso -> { _ui.update { it.copy(mensagem = "Quiz excluído.") }; carregar() }
            is Resultado.Erro -> tratarErro(resultado)
        }
    }

    fun importar(titulo: String, quantidade: Int, dificuldade: String?) = executar {
        when (val resultado = quizRepository.importar(titulo, quantidade, dificuldade)) {
            is Resultado.Sucesso -> {
                _ui.update { it.copy(mensagem = "Quiz importado com ${resultado.dados.perguntas.size} perguntas.") }
                carregar()
            }
            is Resultado.Erro -> tratarErro(resultado)
        }
    }

    fun sair() {
        authRepository.sair()
        _ui.update { it.copy(sessaoExpirada = true) }
    }

    fun mensagemExibida() = _ui.update { it.copy(mensagem = null) }
    fun navegacaoConcluida() = _ui.update { it.copy(salaAberta = null, sessaoExpirada = false) }

    private fun executar(acao: suspend () -> Unit) {
        if (_ui.value.processando) return
        viewModelScope.launch {
            _ui.update { it.copy(processando = true) }
            try {
                acao()
            } finally {
                _ui.update { it.copy(processando = false) }
            }
        }
    }

    private fun tratarErro(erro: Resultado.Erro) {
        if (erro.codigoHttp == HTTP_NAO_AUTORIZADO) {
            authRepository.sair()
            _ui.update { it.copy(sessaoExpirada = true) }
        } else {
            _ui.update { it.copy(mensagem = erro.mensagem) }
        }
    }

    companion object {
        private const val HTTP_NAO_AUTORIZADO = 401

        val Factory = viewModelFactory {
            initializer {
                val container = appContainer()
                MeusQuizzesViewModel(container.quizRepository, container.salaRepository, container.authRepository)
            }
        }
    }
}
