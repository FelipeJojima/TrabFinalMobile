package br.edu.quizmultiplayer.ui.editor

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.createSavedStateHandle
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import br.edu.quizmultiplayer.data.Resultado
import br.edu.quizmultiplayer.data.repository.QuizRepository
import br.edu.quizmultiplayer.ui.appContainer
import br.edu.quizmultiplayer.ui.navigation.Rotas
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class EditarQuizUiState(
    val quizId: Long? = null,
    val titulo: String = "",
    val descricao: String = "",
    val perguntas: List<PerguntaForm> = emptyList(),
    val carregando: Boolean = false,
    val salvando: Boolean = false,
    val erro: String? = null,
    val salvo: Boolean = false,
)

class EditarQuizViewModel(
    savedStateHandle: SavedStateHandle,
    private val repository: QuizRepository,
) : ViewModel() {

    private var proximaChave = 0L
    private val quizId: Long? = savedStateHandle.get<Long>("quizId")?.takeIf { it != Rotas.QUIZ_NOVO }

    private val _ui = MutableStateFlow(EditarQuizUiState(quizId = quizId))
    val ui: StateFlow<EditarQuizUiState> = _ui.asStateFlow()

    init {
        if (quizId == null) {
            _ui.update { it.copy(perguntas = listOf(PerguntaForm(novaChave()))) }
        } else {
            carregar(quizId)
        }
    }

    private fun carregar(id: Long) {
        viewModelScope.launch {
            _ui.update { it.copy(carregando = true) }
            when (val resultado = repository.buscar(id)) {
                is Resultado.Sucesso -> _ui.update {
                    it.copy(
                        carregando = false,
                        titulo = resultado.dados.titulo,
                        descricao = resultado.dados.descricao.orEmpty(),
                        perguntas = QuizFormulario.paraFormulario(resultado.dados, ::novaChave),
                    )
                }
                is Resultado.Erro -> _ui.update { it.copy(carregando = false, erro = resultado.mensagem) }
            }
        }
    }

    fun alterarTitulo(valor: String) = _ui.update { it.copy(titulo = valor, erro = null) }
    fun alterarDescricao(valor: String) = _ui.update { it.copy(descricao = valor) }

    fun alterarEnunciado(chave: Long, valor: String) = alterarPergunta(chave) { it.copy(enunciado = valor) }
    fun alterarTempo(chave: Long, valor: String) =
        alterarPergunta(chave) { it.copy(tempo = valor.filter(Char::isDigit).take(3)) }
    fun alterarAlternativa(chave: Long, indice: Int, valor: String) = alterarPergunta(chave) { pergunta ->
        pergunta.copy(alternativas = pergunta.alternativas.toMutableList().also { it[indice] = valor })
    }
    fun marcarCorreta(chave: Long, indice: Int) = alterarPergunta(chave) { it.copy(indiceCorreta = indice) }

    fun adicionarPergunta() = _ui.update { it.copy(perguntas = it.perguntas + PerguntaForm(novaChave())) }
    fun removerPergunta(chave: Long) = _ui.update { estado ->
        estado.copy(perguntas = estado.perguntas.filterNot { it.chave == chave })
    }

    fun salvar() {
        val estado = _ui.value
        QuizFormulario.validar(estado.titulo, estado.perguntas)?.let { erro ->
            _ui.update { it.copy(erro = erro) }
            return
        }
        viewModelScope.launch {
            _ui.update { it.copy(salvando = true, erro = null) }
            val requisicao = QuizFormulario.paraRequest(estado.titulo, estado.descricao, estado.perguntas)
            when (val resultado = repository.salvar(quizId, requisicao)) {
                is Resultado.Sucesso -> _ui.update { it.copy(salvando = false, salvo = true) }
                is Resultado.Erro -> _ui.update { it.copy(salvando = false, erro = resultado.mensagem) }
            }
        }
    }

    private fun alterarPergunta(chave: Long, transformacao: (PerguntaForm) -> PerguntaForm) = _ui.update { estado ->
        estado.copy(
            erro = null,
            perguntas = estado.perguntas.map { if (it.chave == chave) transformacao(it) else it },
        )
    }

    private fun novaChave(): Long = proximaChave++

    companion object {
        val Factory = viewModelFactory {
            initializer { EditarQuizViewModel(createSavedStateHandle(), appContainer().quizRepository) }
        }
    }
}
