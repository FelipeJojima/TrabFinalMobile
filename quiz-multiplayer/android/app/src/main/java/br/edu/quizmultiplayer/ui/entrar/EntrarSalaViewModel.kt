package br.edu.quizmultiplayer.ui.entrar

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import br.edu.quizmultiplayer.data.Resultado
import br.edu.quizmultiplayer.data.repository.SalaRepository
import br.edu.quizmultiplayer.ui.appContainer
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class EntrarSalaUiState(
    val codigo: String = "",
    val apelido: String = "",
    val carregando: Boolean = false,
    val erro: String? = null,
    val salaConfirmada: String? = null,
)

class EntrarSalaViewModel(private val repository: SalaRepository) : ViewModel() {

    private val _ui = MutableStateFlow(EntrarSalaUiState())
    val ui: StateFlow<EntrarSalaUiState> = _ui.asStateFlow()

    fun alterarCodigo(valor: String) = _ui.update {
        it.copy(codigo = valor.uppercase().filter(Char::isLetterOrDigit).take(TAMANHO_CODIGO), erro = null)
    }

    fun alterarApelido(valor: String) = _ui.update { it.copy(apelido = valor.take(TAMANHO_MAX_APELIDO), erro = null) }

    fun entrar() {
        val estado = _ui.value
        val erro = when {
            estado.codigo.length != TAMANHO_CODIGO -> "O código da sala tem $TAMANHO_CODIGO caracteres."
            estado.apelido.trim().length < 2 -> "O apelido precisa ter ao menos 2 caracteres."
            else -> null
        }
        if (erro != null) {
            _ui.update { it.copy(erro = erro) }
            return
        }
        viewModelScope.launch {
            _ui.update { it.copy(carregando = true, erro = null) }
            when (val resultado = repository.entrar(estado.codigo, estado.apelido)) {
                is Resultado.Sucesso -> _ui.update { it.copy(carregando = false, salaConfirmada = resultado.dados.codigo) }
                is Resultado.Erro -> _ui.update { it.copy(carregando = false, erro = resultado.mensagem) }
            }
        }
    }

    fun navegacaoConcluida() = _ui.update { it.copy(salaConfirmada = null) }

    companion object {
        const val TAMANHO_CODIGO = 6
        const val TAMANHO_MAX_APELIDO = 20

        val Factory = viewModelFactory {
            initializer { EntrarSalaViewModel(appContainer().salaRepository) }
        }
    }
}
