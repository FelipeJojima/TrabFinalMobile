package br.edu.quizmultiplayer.ui.entrar

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import br.edu.quizmultiplayer.ui.components.BarraSuperior
import br.edu.quizmultiplayer.ui.components.BotaoComCarregamento

@Composable
fun EntrarSalaScreen(
    onVoltar: () -> Unit,
    onEntrou: (codigo: String) -> Unit,
    viewModel: EntrarSalaViewModel = viewModel(factory = EntrarSalaViewModel.Factory),
) {
    val ui by viewModel.ui.collectAsStateWithLifecycle()

    LaunchedEffect(ui.salaConfirmada) {
        ui.salaConfirmada?.let { codigo ->
            viewModel.navegacaoConcluida()
            onEntrou(codigo)
        }
    }

    Scaffold(topBar = { BarraSuperior("Entrar numa sala", onVoltar) }) { padding ->
        Column(
            modifier = Modifier.padding(padding).fillMaxSize().padding(24.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            Text(
                "Peça ao anfitrião o código exibido na tela dele.",
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            OutlinedTextField(
                value = ui.codigo,
                onValueChange = viewModel::alterarCodigo,
                label = { Text("Código da sala") },
                singleLine = true,
                textStyle = TextStyle(
                    fontSize = 28.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 6.sp,
                    textAlign = TextAlign.Center,
                ),
                keyboardOptions = KeyboardOptions(
                    capitalization = KeyboardCapitalization.Characters,
                    imeAction = ImeAction.Next,
                ),
                modifier = Modifier.fillMaxWidth(),
            )
            OutlinedTextField(
                value = ui.apelido,
                onValueChange = viewModel::alterarApelido,
                label = { Text("Seu apelido") },
                singleLine = true,
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
                modifier = Modifier.fillMaxWidth(),
            )
            ui.erro?.let { Text(it, color = MaterialTheme.colorScheme.error) }
            BotaoComCarregamento(texto = "Entrar", carregando = ui.carregando, onClick = viewModel::entrar)
        }
    }
}
