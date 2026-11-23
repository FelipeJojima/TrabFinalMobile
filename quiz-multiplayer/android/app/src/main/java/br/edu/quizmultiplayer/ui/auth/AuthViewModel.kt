package br.edu.quizmultiplayer.ui.auth

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import br.edu.quizmultiplayer.data.Resultado
import br.edu.quizmultiplayer.data.repository.AuthRepository
import br.edu.quizmultiplayer.ui.appContainer
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class AuthUiState(
    val modoCadastro: Boolean = false,
    val nome: String = "",
    val email: String = "",
    val senha: String = "",
    val carregando: Boolean = false,
    val erro: String? = null,
    val autenticado: Boolean = false,
)

class AuthViewModel(private val repository: AuthRepository) : ViewModel() {

    private val _ui = MutableStateFlow(AuthUiState())
    val ui: StateFlow<AuthUiState> = _ui.asStateFlow()

    fun alterarNome(valor: String) = _ui.update { it.copy(nome = valor, erro = null) }
    fun alterarEmail(valor: String) = _ui.update { it.copy(email = valor, erro = null) }
    fun alterarSenha(valor: String) = _ui.update { it.copy(senha = valor, erro = null) }
    fun alternarModo() = _ui.update { it.copy(modoCadastro = !it.modoCadastro, erro = null) }

    fun enviar() {
        val estado = _ui.value
        validar(estado)?.let { erro ->
            _ui.update { it.copy(erro = erro) }
            return
        }
        viewModelScope.launch {
            _ui.update { it.copy(carregando = true, erro = null) }
            val resultado = if (estado.modoCadastro) {
                repository.cadastrar(estado.nome, estado.email, estado.senha)
            } else {
                repository.entrar(estado.email, estado.senha)
            }
            _ui.update {
                when (resultado) {
                    is Resultado.Sucesso -> it.copy(carregando = false, autenticado = true)
                    is Resultado.Erro -> it.copy(carregando = false, erro = resultado.mensagem)
                }
            }
        }
    }

    private fun validar(estado: AuthUiState): String? = when {
        estado.modoCadastro && estado.nome.isBlank() -> "Informe o seu nome."
        estado.email.isBlank() -> "Informe o e-mail."
        estado.senha.length < 6 -> "A senha deve ter pelo menos 6 caracteres."
        else -> null
    }

    companion object {
        val Factory = viewModelFactory {
            initializer { AuthViewModel(appContainer().authRepository) }
        }
    }
}
