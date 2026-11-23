package br.edu.quizmultiplayer.ui.quizzes

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.CloudDownload
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import br.edu.quizmultiplayer.data.remote.QuizResumo
import br.edu.quizmultiplayer.ui.components.BarraSuperior
import br.edu.quizmultiplayer.ui.components.Carregando
import br.edu.quizmultiplayer.ui.components.MensagemDeErro

@Composable
fun MeusQuizzesScreen(
    onVoltar: () -> Unit,
    onNovoQuiz: () -> Unit,
    onEditarQuiz: (Long) -> Unit,
    onSalaAberta: (codigo: String) -> Unit,
    onSessaoEncerrada: () -> Unit,
    viewModel: MeusQuizzesViewModel = viewModel(factory = MeusQuizzesViewModel.Factory),
) {
    val ui by viewModel.ui.collectAsStateWithLifecycle()
    val snackbar = remember { SnackbarHostState() }
    var quizParaExcluir by remember { mutableStateOf<QuizResumo?>(null) }
    var mostrarImportacao by rememberSaveable { mutableStateOf(false) }

    // Recarrega sempre que a tela volta a ser exibida (ex.: depois de editar um quiz).
    LaunchedEffect(Unit) { viewModel.carregar() }

    LaunchedEffect(ui.mensagem) {
        ui.mensagem?.let {
            snackbar.showSnackbar(it)
            viewModel.mensagemExibida()
        }
    }
    LaunchedEffect(ui.salaAberta, ui.sessaoExpirada) {
        val sala = ui.salaAberta
        when {
            sala != null -> { viewModel.navegacaoConcluida(); onSalaAberta(sala) }
            ui.sessaoExpirada -> { viewModel.navegacaoConcluida(); onSessaoEncerrada() }
        }
    }

    Scaffold(
        topBar = {
            BarraSuperior("Meus quizzes", onVoltar) {
                IconButton(onClick = { mostrarImportacao = true }) {
                    Icon(Icons.Filled.CloudDownload, contentDescription = "Importar perguntas")
                }
                IconButton(onClick = viewModel::sair) {
                    Icon(Icons.AutoMirrored.Filled.Logout, contentDescription = "Sair")
                }
            }
        },
        floatingActionButton = {
            ExtendedFloatingActionButton(
                onClick = onNovoQuiz,
                icon = { Icon(Icons.Filled.Add, contentDescription = null) },
                text = { Text("Novo quiz") },
            )
        },
        snackbarHost = { SnackbarHost(snackbar) },
    ) { padding ->
        Column(Modifier.padding(padding).fillMaxSize()) {
            if (ui.processando) LinearProgressIndicator(Modifier.fillMaxWidth())
            when {
                ui.carregando -> Carregando()
                ui.erroCarregamento != null && ui.quizzes.isEmpty() ->
                    MensagemDeErro(ui.erroCarregamento.orEmpty(), viewModel::carregar)
                ui.quizzes.isEmpty() -> ListaVazia()
                else -> LazyColumn(
                    contentPadding = PaddingValues(16.dp, 16.dp, 16.dp, 96.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    items(ui.quizzes, key = { it.id }) { quiz ->
                        CartaoQuiz(
                            quiz = quiz,
                            habilitado = !ui.processando,
                            onAbrirSala = { viewModel.abrirSala(quiz.id) },
                            onEditar = { onEditarQuiz(quiz.id) },
                            onDuplicar = { viewModel.duplicar(quiz.id) },
                            onExcluir = { quizParaExcluir = quiz },
                        )
                    }
                }
            }
        }
    }

    quizParaExcluir?.let { quiz ->
        AlertDialog(
            onDismissRequest = { quizParaExcluir = null },
            title = { Text("Excluir quiz?") },
            text = { Text("\"${quiz.titulo}\" será removido permanentemente.") },
            confirmButton = {
                TextButton(onClick = { viewModel.excluir(quiz.id); quizParaExcluir = null }) { Text("Excluir") }
            },
            dismissButton = { TextButton(onClick = { quizParaExcluir = null }) { Text("Cancelar") } },
        )
    }

    if (mostrarImportacao) {
        DialogoImportacao(
            onConfirmar = { titulo, quantidade, dificuldade ->
                mostrarImportacao = false
                viewModel.importar(titulo, quantidade, dificuldade)
            },
            onCancelar = { mostrarImportacao = false },
        )
    }
}

@Composable
private fun CartaoQuiz(
    quiz: QuizResumo,
    habilitado: Boolean,
    onAbrirSala: () -> Unit,
    onEditar: () -> Unit,
    onDuplicar: () -> Unit,
    onExcluir: () -> Unit,
) {
    Card(modifier = Modifier.fillMaxWidth()) {
        Column(Modifier.padding(16.dp)) {
            Text(quiz.titulo, style = MaterialTheme.typography.titleMedium)
            quiz.descricao?.let {
                Text(it, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            Text(
                "${quiz.totalPerguntas} pergunta(s)",
                style = MaterialTheme.typography.labelMedium,
                modifier = Modifier.padding(top = 4.dp),
            )
            Row(Modifier.fillMaxWidth().padding(top = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                Button(onClick = onAbrirSala, enabled = habilitado) {
                    Icon(Icons.Filled.PlayArrow, contentDescription = null)
                    Spacer(Modifier.width(4.dp))
                    Text("Abrir sala")
                }
                Spacer(Modifier.weight(1f))
                IconButton(onClick = onEditar, enabled = habilitado) {
                    Icon(Icons.Filled.Edit, contentDescription = "Editar")
                }
                IconButton(onClick = onDuplicar, enabled = habilitado) {
                    Icon(Icons.Filled.ContentCopy, contentDescription = "Duplicar")
                }
                IconButton(onClick = onExcluir, enabled = habilitado) {
                    Icon(Icons.Filled.Delete, contentDescription = "Excluir")
                }
            }
        }
    }
}

@Composable
private fun ListaVazia() {
    Box(Modifier.fillMaxSize().padding(32.dp), contentAlignment = Alignment.Center) {
        Text(
            "Você ainda não tem quizzes.\nCrie um novo ou importe perguntas prontas pelo ícone de nuvem.",
            textAlign = TextAlign.Center,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

private val DIFICULDADES = listOf(null to "Qualquer", "easy" to "Fácil", "medium" to "Média", "hard" to "Difícil")

@Composable
private fun DialogoImportacao(onConfirmar: (String, Int, String?) -> Unit, onCancelar: () -> Unit) {
    var titulo by rememberSaveable { mutableStateOf("Quiz importado") }
    var quantidade by rememberSaveable { mutableStateOf("10") }
    var dificuldade by rememberSaveable { mutableStateOf<String?>(null) }
    val quantidadeValida = quantidade.toIntOrNull()?.takeIf { it in 1..20 }

    AlertDialog(
        onDismissRequest = onCancelar,
        title = { Text("Importar do Open Trivia DB") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text("As perguntas vêm em inglês.", style = MaterialTheme.typography.bodySmall)
                OutlinedTextField(titulo, { titulo = it }, label = { Text("Título") }, singleLine = true)
                OutlinedTextField(
                    value = quantidade,
                    onValueChange = { quantidade = it.filter(Char::isDigit).take(2) },
                    label = { Text("Quantidade (1 a 20)") },
                    singleLine = true,
                    isError = quantidadeValida == null,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                )
                Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    DIFICULDADES.forEach { (valor, rotulo) ->
                        FilterChip(
                            selected = dificuldade == valor,
                            onClick = { dificuldade = valor },
                            label = { Text(rotulo) },
                        )
                    }
                }
            }
        },
        confirmButton = {
            TextButton(
                onClick = { quantidadeValida?.let { onConfirmar(titulo, it, dificuldade) } },
                enabled = titulo.isNotBlank() && quantidadeValida != null,
            ) { Text("Importar") }
        },
        dismissButton = { TextButton(onClick = onCancelar) { Text("Cancelar") } },
    )
}
