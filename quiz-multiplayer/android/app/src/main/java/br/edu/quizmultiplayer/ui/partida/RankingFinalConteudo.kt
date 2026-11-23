package br.edu.quizmultiplayer.ui.partida

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import br.edu.quizmultiplayer.data.remote.JogadorResumo
import br.edu.quizmultiplayer.ui.components.BotaoComCarregamento

private val CoresPodio = listOf(Color(0xFFD4A017), Color(0xFF9EA7AD), Color(0xFFB0703C))

@Composable
fun RankingFinalConteudo(
    ranking: List<JogadorResumo>,
    jogadorAtual: JogadorResumo?,
    onSair: () -> Unit,
) {
    Column(
        modifier = Modifier.fillMaxSize().padding(16.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Icon(
            Icons.Filled.EmojiEvents,
            contentDescription = null,
            tint = CoresPodio.first(),
            modifier = Modifier.padding(top = 8.dp).size(72.dp),
        )
        Text("Fim de jogo!", style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold)
        jogadorAtual?.let {
            Text(
                "Você terminou em ${it.posicao}º lugar com ${it.pontuacao} pontos.",
                style = MaterialTheme.typography.bodyLarge,
            )
        }

        LazyColumn(Modifier.weight(1f).fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            items(ranking, key = { it.apelido }) { jogador ->
                val corPodio = CoresPodio.getOrNull(jogador.posicao - 1)
                val souEu = jogador.apelido == jogadorAtual?.apelido
                Card(
                    colors = CardDefaults.cardColors(
                        containerColor = when {
                            souEu -> MaterialTheme.colorScheme.primaryContainer
                            else -> MaterialTheme.colorScheme.surfaceVariant
                        },
                    ),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Row(Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            "${jogador.posicao}º",
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Black,
                            color = corPodio ?: MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.width(56.dp),
                        )
                        Text(jogador.apelido, style = MaterialTheme.typography.titleMedium, modifier = Modifier.weight(1f))
                        Text("${jogador.pontuacao} pts", style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.SemiBold)
                    }
                }
            }
        }
        BotaoComCarregamento(texto = "Sair", carregando = false, onClick = onSair)
    }
}
