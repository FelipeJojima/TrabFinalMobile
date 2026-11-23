package br.edu.quizmultiplayer.ui.partida

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import br.edu.quizmultiplayer.data.remote.EstadoSala
import br.edu.quizmultiplayer.data.remote.JogadorResumo
import br.edu.quizmultiplayer.ui.components.BotaoComCarregamento
import br.edu.quizmultiplayer.ui.navigation.Papel
import br.edu.quizmultiplayer.ui.theme.CoresAlternativas

private const val TAMANHO_PLACAR = 5

@Composable
fun ResultadoConteudo(
    estado: EstadoSala,
    papel: Papel,
    acaoEmAndamento: Boolean,
    onAvancar: () -> Unit,
) {
    val pergunta = estado.pergunta ?: return

    Column(
        modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        if (papel == Papel.JOGADOR) FeedbackDoJogador(estado)

        Text(pergunta.enunciado, style = MaterialTheme.typography.titleMedium, textAlign = TextAlign.Center,
            modifier = Modifier.fillMaxWidth())

        GradeAlternativas(pergunta.alternativas) { indice, alternativa, modifier ->
            val correta = alternativa.id == pergunta.alternativaCorretaId
            CartaoAlternativa(
                indice = indice,
                texto = alternativa.texto,
                modifier = modifier,
                destaque = if (correta) DestaqueAlternativa.CORRETA else DestaqueAlternativa.APAGADA,
                rodape = "${alternativa.totalRespostas ?: 0} voto(s)",
            )
        }

        Placar(estado.jogadores.take(TAMANHO_PLACAR))

        if (papel == Papel.ANFITRIAO) {
            BotaoComCarregamento(
                texto = if (estado.possuiProximaPergunta) "Próxima pergunta" else "Ver resultado final",
                carregando = acaoEmAndamento,
                onClick = onAvancar,
            )
        } else {
            Text(
                "Aguardando o anfitrião avançar…",
                style = MaterialTheme.typography.bodyMedium,
                textAlign = TextAlign.Center,
                modifier = Modifier.fillMaxWidth(),
            )
        }
    }
}

@Composable
private fun FeedbackDoJogador(estado: EstadoSala) {
    val resposta = estado.minhaResposta
    val (titulo, cor) = when {
        resposta == null -> "Você não respondeu a tempo" to MaterialTheme.colorScheme.outline
        resposta.correta == true -> "Você acertou! +${resposta.pontos ?: 0} pontos" to CoresAlternativas.acerto
        else -> "Não foi dessa vez" to CoresAlternativas.erro
    }
    Card(
        colors = CardDefaults.cardColors(containerColor = cor, contentColor = Color.White),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(Modifier.fillMaxWidth().padding(20.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            Text(titulo, style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold,
                textAlign = TextAlign.Center)
            estado.jogadorAtual?.let {
                Text("Você está em ${it.posicao}º lugar com ${it.pontuacao} pontos",
                    style = MaterialTheme.typography.bodyLarge)
            }
        }
    }
}

@Composable
private fun Placar(jogadores: List<JogadorResumo>) {
    Card(Modifier.fillMaxWidth()) {
        Column(Modifier.padding(16.dp)) {
            Text("Placar", style = MaterialTheme.typography.titleMedium, modifier = Modifier.padding(bottom = 8.dp))
            jogadores.forEachIndexed { indice, jogador ->
                if (indice > 0) HorizontalDivider()
                Row(Modifier.fillMaxWidth().padding(vertical = 8.dp)) {
                    Text("${jogador.posicao}º", fontWeight = FontWeight.Bold, modifier = Modifier.padding(end = 12.dp))
                    Text(jogador.apelido, modifier = Modifier.weight(1f))
                    Text("${jogador.pontuacao}", fontWeight = FontWeight.SemiBold)
                }
            }
        }
    }
}
