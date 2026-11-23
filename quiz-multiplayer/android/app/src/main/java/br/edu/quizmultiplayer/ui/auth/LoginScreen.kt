package br.edu.quizmultiplayer.ui.auth

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import br.edu.quizmultiplayer.ui.components.BarraSuperior
import br.edu.quizmultiplayer.ui.components.BotaoComCarregamento

@Composable
fun LoginScreen(
    onVoltar: () -> Unit,
    onAutenticado: () -> Unit,
    viewModel: AuthViewModel = viewModel(factory = AuthViewModel.Factory),
) {
    val ui by viewModel.ui.collectAsStateWithLifecycle()

    LaunchedEffect(ui.autenticado) {
        if (ui.autenticado) onAutenticado()
    }

    Scaffold(
        topBar = { BarraSuperior(if (ui.modoCadastro) "Criar conta" else "Entrar como anfitrião", onVoltar) },
    ) { padding ->
        Column(
            modifier = Modifier
                .padding(padding)
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(24.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            if (ui.modoCadastro) {
                OutlinedTextField(
                    value = ui.nome,
                    onValueChange = viewModel::alterarNome,
                    label = { Text("Nome") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
            }
            OutlinedTextField(
                value = ui.email,
                onValueChange = viewModel::alterarEmail,
                label = { Text("E-mail") },
                singleLine = true,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email, imeAction = ImeAction.Next),
                modifier = Modifier.fillMaxWidth(),
            )
            OutlinedTextField(
                value = ui.senha,
                onValueChange = viewModel::alterarSenha,
                label = { Text("Senha") },
                singleLine = true,
                visualTransformation = PasswordVisualTransformation(),
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password, imeAction = ImeAction.Done),
                modifier = Modifier.fillMaxWidth(),
            )
            ui.erro?.let { Text(it, color = MaterialTheme.colorScheme.error) }

            BotaoComCarregamento(
                texto = if (ui.modoCadastro) "Criar conta" else "Entrar",
                carregando = ui.carregando,
                onClick = viewModel::enviar,
            )
            TextButton(onClick = viewModel::alternarModo) {
                Text(if (ui.modoCadastro) "Já tenho conta" else "Não tenho conta? Cadastre-se")
            }
            if (!ui.modoCadastro) {
                Text(
                    "Conta de demonstração: demo@quiz.com / 123456",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}
