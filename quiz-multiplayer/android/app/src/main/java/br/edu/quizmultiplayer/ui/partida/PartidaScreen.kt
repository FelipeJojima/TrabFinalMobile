package br.edu.quizmultiplayer.ui.partida

import android.media.AudioManager
import android.media.ToneGenerator
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.StopCircle
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.LifecycleStartEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import br.edu.quizmultiplayer.data.remote.EstadoSala
import br.edu.quizmultiplayer.data.remote.StatusSala
import br.edu.quizmultiplayer.ui.components.BarraSuperior
import br.edu.quizmultiplayer.ui.components.Carregando
import br.edu.quizmultiplayer.ui.components.MensagemDeErro
import br.edu.quizmultiplayer.ui.navigation.Papel
import kotlinx.coroutines.delay

@Composable
fun PartidaScreen(
    onSair: () -> Unit,
    viewModel: PartidaViewModel = viewModel(factory = PartidaViewModel.Factory),
) {
    val ui by viewModel.ui.collectAsStateWithLifecycle()
    val snackbar = remember { SnackbarHostState() }
    var confirmarEncerramento by rememberSaveable { mutableStateOf(false) }

    // Se o anfitrião simplesmente saísse, a sala ficaria parada para todos.
    // Por isso, sair com a partida em andamento pede confirmação para encerrá-la.
    val status = ui.estado?.status
    val anfitriaoComPartidaAberta = ui.papel == Papel.ANFITRIAO && status != null && status != StatusSala.FINALIZADA
    val voltar: () -> Unit = {
        if (anfitriaoComPartidaAberta) {
            confirmarEncerramento = true
        } else {
            onSair()
        }
    }
    BackHandler(enabled = anfitriaoComPartidaAberta) { confirmarEncerramento = true }

    // O polling só roda com a tela visível: para quando o app vai para segundo plano.
    LifecycleStartEffect(Unit) {
        viewModel.iniciarAtualizacao()
        onStopOrDispose { viewModel.pararAtualizacao() }
    }

    LaunchedEffect(ui.mensagem) {
        ui.mensagem?.let {
            snackbar.showSnackbar(it)
            viewModel.mensagemExibida()
        }
    }

    if (ui.papel == Papel.JOGADOR) {
        EfeitoSonoroDoResultado(ui.estado, ui.ultimaPerguntaSonorizada, viewModel::somTocado)
    }

    Scaffold(
        topBar = {
            BarraSuperior(ui.estado?.tituloQuiz ?: "Sala ${ui.codigo}", voltar) {
                if (anfitriaoComPartidaAberta) {
                    IconButton(onClick = { confirmarEncerramento = true }, enabled = !ui.acaoEmAndamento) {
                        Icon(Icons.Filled.StopCircle, contentDescription = "Encerrar partida")
                    }
                }
            }
        },
        snackbarHost = { SnackbarHost(snackbar) },
    ) { padding ->
        Column(Modifier.padding(padding).fillMaxSize()) {
            val estado = ui.estado
            if (estado != null && ui.erroConexao != null) {
                Text(
                    "Conexão instável, tentando reconectar…",
                    style = MaterialTheme.typography.labelMedium,
                    textAlign = TextAlign.Center,
                    color = MaterialTheme.colorScheme.onErrorContainer,
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(MaterialTheme.colorScheme.errorContainer)
                        .padding(6.dp),
                )
            }
            Box(Modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
                when {
                    estado == null && ui.erroConexao != null ->
                        MensagemDeErro(ui.erroConexao.orEmpty(), viewModel::iniciarAtualizacao)
                    estado == null -> Carregando()
                    else -> ConteudoDaPartida(estado, ui, viewModel, onSair)
                }
            }
        }
    }

    if (confirmarEncerramento) {
        AlertDialog(
            onDismissRequest = { confirmarEncerramento = false },
            title = { Text("Encerrar a partida?") },
            text = { Text("O jogo termina para todos os jogadores e o placar atual vira o resultado final.") },
            confirmButton = {
                TextButton(onClick = {
                    confirmarEncerramento = false
                    viewModel.encerrarPartida()
                }) { Text("Encerrar") }
            },
            dismissButton = {
                TextButton(onClick = { confirmarEncerramento = false }) { Text("Continuar jogando") }
            },
        )
    }
}

@Composable
private fun ConteudoDaPartida(
    estado: EstadoSala,
    ui: PartidaUiState,
    viewModel: PartidaViewModel,
    onSair: () -> Unit,
) {
    when (estado.status) {
        StatusSala.AGUARDANDO_JOGADORES -> LobbyConteudo(
            estado = estado,
            papel = ui.papel,
            acaoEmAndamento = ui.acaoEmAndamento,
            onIniciar = viewModel::iniciarPartida,
        )
        StatusSala.PERGUNTA_ATIVA -> PerguntaAtivaConteudo(
            estado = estado,
            papel = ui.papel,
            recebidoEmMs = ui.recebidoEmMs,
            alternativaEnviadaId = ui.alternativaEnviadaId ?: estado.minhaResposta?.alternativaId,
            acaoEmAndamento = ui.acaoEmAndamento,
            onResponder = viewModel::responder,
            onEncerrar = viewModel::avancar,
        )
        StatusSala.RESULTADO_PERGUNTA -> ResultadoConteudo(
            estado = estado,
            papel = ui.papel,
            acaoEmAndamento = ui.acaoEmAndamento,
            onAvancar = viewModel::avancar,
        )
        StatusSala.FINALIZADA -> RankingFinalConteudo(
            ranking = ui.rankingFinal.ifEmpty { estado.jogadores },
            jogadorAtual = estado.jogadorAtual,
            onSair = onSair,
        )
    }
}

/**
 * Toca um bipe de acerto ou erro quando o resultado de uma pergunta aparece para o jogador.
 * O ViewModel guarda qual pergunta já tocou, então recriar a tela não repete o som.
 */
@Composable
private fun EfeitoSonoroDoResultado(estado: EstadoSala?, jaSonorizada: Long?, onSomTocado: (Long) -> Unit) {
    val perguntaParaSonorizar = estado
        ?.takeIf { it.status == StatusSala.RESULTADO_PERGUNTA }
        ?.pergunta?.id
        ?.takeIf { it != jaSonorizada }
    val acertou = estado?.minhaResposta?.correta == true

    LaunchedEffect(perguntaParaSonorizar) {
        val perguntaId = perguntaParaSonorizar ?: return@LaunchedEffect
        tocarBipe(acertou)
        onSomTocado(perguntaId)
    }
}

private suspend fun tocarBipe(acertou: Boolean) {
    val gerador = runCatching { ToneGenerator(AudioManager.STREAM_MUSIC, VOLUME_BIPE) }.getOrNull() ?: return
    try {
        gerador.startTone(if (acertou) ToneGenerator.TONE_PROP_ACK else ToneGenerator.TONE_PROP_NACK, DURACAO_BIPE_MS)
        delay(DURACAO_BIPE_MS + 100L)
    } finally {
        gerador.release()
    }
}

private const val VOLUME_BIPE = 80
private const val DURACAO_BIPE_MS = 300
