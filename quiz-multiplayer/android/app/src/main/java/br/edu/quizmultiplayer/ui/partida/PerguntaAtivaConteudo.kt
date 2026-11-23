package br.edu.quizmultiplayer.ui.partida

import android.os.SystemClock
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Card
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import br.edu.quizmultiplayer.data.remote.EstadoSala
import br.edu.quizmultiplayer.ui.components.BotaoComCarregamento
import br.edu.quizmultiplayer.ui.navigation.Papel
import br.edu.quizmultiplayer.util.TempoUtils
import kotlinx.coroutines.delay

@Composable
fun PerguntaAtivaConteudo(
    estado: EstadoSala,
    papel: Papel,
    recebidoEmMs: Long,
    alternativaEnviadaId: Long?,
    acaoEmAndamento: Boolean,
    onResponder: (Long) -> Unit,
    onEncerrar: () -> Unit,
) {
    val pergunta = estado.pergunta ?: return
    val restanteMs = rememberTempoRestante(estado.tempoRestanteMs, recebidoEmMs)
    val tempoAcabou = restanteMs == 0L

    Column(
        modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                "Pergunta ${estado.numeroPerguntaAtual} de ${estado.totalPerguntas}",
                style = MaterialTheme.typography.titleSmall,
                modifier = Modifier.weight(1f),
            )
            Text(
                "${TempoUtils.segundosParaExibir(restanteMs)}s",
                style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.Bold,
                color = if (restanteMs < 5_000) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.primary,
            )
        }
        LinearProgressIndicator(
            progress = { TempoUtils.fracaoRestante(restanteMs, pergunta.tempoLimiteSegundos) },
            modifier = Modifier.fillMaxWidth().height(8.dp),
        )
        Card(Modifier.fillMaxWidth()) {
            Text(
                pergunta.enunciado,
                style = MaterialTheme.typography.headlineSmall,
                textAlign = TextAlign.Center,
                modifier = Modifier.fillMaxWidth().padding(24.dp),
            )
        }

        val podeResponder = papel == Papel.JOGADOR && alternativaEnviadaId == null && !tempoAcabou
        GradeAlternativas(pergunta.alternativas) { indice, alternativa, modifier ->
            val destaque = when {
                alternativaEnviadaId == null -> DestaqueAlternativa.NORMAL
                alternativa.id == alternativaEnviadaId -> DestaqueAlternativa.ESCOLHIDA
                else -> DestaqueAlternativa.APAGADA
            }
            CartaoAlternativa(
                indice = indice,
                texto = alternativa.texto,
                modifier = modifier,
                destaque = destaque,
                onClick = if (podeResponder) ({ onResponder(alternativa.id) }) else null,
            )
        }

        Text(
            "Respostas recebidas: ${estado.respostasRecebidas} de ${estado.totalJogadores}",
            style = MaterialTheme.typography.bodyMedium,
            modifier = Modifier.fillMaxWidth(),
            textAlign = TextAlign.Center,
        )

        when {
            papel == Papel.ANFITRIAO -> BotaoComCarregamento(
                texto = "Encerrar pergunta",
                carregando = acaoEmAndamento,
                onClick = onEncerrar,
            )
            alternativaEnviadaId != null -> AvisoCentral("Resposta enviada! Aguardando os outros jogadores…")
            tempoAcabou -> AvisoCentral("Tempo esgotado!")
        }
    }
}

@Composable
private fun AvisoCentral(texto: String) {
    Text(
        texto,
        style = MaterialTheme.typography.titleMedium,
        textAlign = TextAlign.Center,
        modifier = Modifier.fillMaxWidth(),
    )
}

/** Recalcula o tempo restante a cada 100 ms a partir do último valor informado pelo servidor. */
@Composable
private fun rememberTempoRestante(tempoInformadoMs: Long, recebidoEmMs: Long): Long {
    var agora by remember { mutableLongStateOf(SystemClock.elapsedRealtime()) }
    LaunchedEffect(tempoInformadoMs, recebidoEmMs) {
        while (true) {
            agora = SystemClock.elapsedRealtime()
            if (TempoUtils.restanteMs(tempoInformadoMs, recebidoEmMs, agora) == 0L) break
            delay(100)
        }
    }
    return TempoUtils.restanteMs(tempoInformadoMs, recebidoEmMs, agora)
}
