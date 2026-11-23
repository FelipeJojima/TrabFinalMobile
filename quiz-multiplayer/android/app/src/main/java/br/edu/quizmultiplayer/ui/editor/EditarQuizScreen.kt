package br.edu.quizmultiplayer.ui.editor

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material3.Card
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import br.edu.quizmultiplayer.ui.components.BarraSuperior
import br.edu.quizmultiplayer.ui.components.Carregando
import br.edu.quizmultiplayer.ui.theme.CoresAlternativas

@Composable
fun EditarQuizScreen(
    onVoltar: () -> Unit,
    viewModel: EditarQuizViewModel = viewModel(factory = EditarQuizViewModel.Factory),
) {
    val ui by viewModel.ui.collectAsStateWithLifecycle()

    LaunchedEffect(ui.salvo) {
        if (ui.salvo) onVoltar()
    }

    Scaffold(
        topBar = {
            BarraSuperior(if (ui.quizId == null) "Novo quiz" else "Editar quiz", onVoltar) {
                if (ui.salvando) {
                    CircularProgressIndicator(Modifier.padding(12.dp).size(24.dp), strokeWidth = 2.dp)
                } else {
                    IconButton(onClick = viewModel::salvar, enabled = !ui.carregando) {
                        Icon(Icons.Filled.Check, contentDescription = "Salvar")
                    }
                }
            }
        },
    ) { padding ->
        if (ui.carregando) {
            Carregando(Modifier.padding(padding))
            return@Scaffold
        }
        LazyColumn(
            modifier = Modifier.padding(padding).fillMaxSize(),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            item {
                ui.erro?.let {
                    Text(it, color = MaterialTheme.colorScheme.error, modifier = Modifier.padding(bottom = 8.dp))
                }
                OutlinedTextField(
                    value = ui.titulo,
                    onValueChange = viewModel::alterarTitulo,
                    label = { Text("Título") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
                OutlinedTextField(
                    value = ui.descricao,
                    onValueChange = viewModel::alterarDescricao,
                    label = { Text("Descrição (opcional)") },
                    modifier = Modifier.fillMaxWidth().padding(top = 8.dp),
                )
            }
            itemsIndexed(ui.perguntas, key = { _, pergunta -> pergunta.chave }) { indice, pergunta ->
                CartaoPergunta(
                    numero = indice + 1,
                    pergunta = pergunta,
                    podeRemover = ui.perguntas.size > 1,
                    viewModel = viewModel,
                )
            }
            item {
                OutlinedButton(onClick = viewModel::adicionarPergunta, modifier = Modifier.fillMaxWidth()) {
                    Icon(Icons.Filled.Add, contentDescription = null)
                    Spacer(Modifier.width(8.dp))
                    Text("Adicionar pergunta")
                }
            }
        }
    }
}

@Composable
private fun CartaoPergunta(
    numero: Int,
    pergunta: PerguntaForm,
    podeRemover: Boolean,
    viewModel: EditarQuizViewModel,
) {
    Card(Modifier.fillMaxWidth()) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text("Pergunta $numero", style = MaterialTheme.typography.titleMedium, modifier = Modifier.weight(1f))
                if (podeRemover) {
                    IconButton(onClick = { viewModel.removerPergunta(pergunta.chave) }) {
                        Icon(Icons.Filled.Delete, contentDescription = "Remover pergunta $numero")
                    }
                }
            }
            OutlinedTextField(
                value = pergunta.enunciado,
                onValueChange = { viewModel.alterarEnunciado(pergunta.chave, it) },
                label = { Text("Enunciado") },
                modifier = Modifier.fillMaxWidth(),
            )
            OutlinedTextField(
                value = pergunta.tempo,
                onValueChange = { viewModel.alterarTempo(pergunta.chave, it) },
                label = { Text("Tempo (segundos)") },
                singleLine = true,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                modifier = Modifier.width(180.dp),
            )
            Text(
                "Marque a alternativa correta. Deixe em branco as que não usar.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            pergunta.alternativas.forEachIndexed { indice, texto ->
                Row(verticalAlignment = Alignment.CenterVertically) {
                    RadioButton(
                        selected = pergunta.indiceCorreta == indice,
                        onClick = { viewModel.marcarCorreta(pergunta.chave, indice) },
                    )
                    OutlinedTextField(
                        value = texto,
                        onValueChange = { viewModel.alterarAlternativa(pergunta.chave, indice, it) },
                        label = { Text("Alternativa ${CoresAlternativas.letra(indice)}") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
            }
        }
    }
}
