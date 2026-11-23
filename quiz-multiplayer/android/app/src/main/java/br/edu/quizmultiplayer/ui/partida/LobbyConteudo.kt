package br.edu.quizmultiplayer.ui.partida

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Person
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.ListItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import br.edu.quizmultiplayer.data.remote.EstadoSala
import br.edu.quizmultiplayer.ui.components.BotaoComCarregamento
import br.edu.quizmultiplayer.ui.navigation.Papel

@Composable
fun LobbyConteudo(
    estado: EstadoSala,
    papel: Papel,
    acaoEmAndamento: Boolean,
    onIniciar: () -> Unit,
) {
    Column(
        modifier = Modifier.fillMaxSize().padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        Card(
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer),
            modifier = Modifier.fillMaxWidth(),
        ) {
            Column(Modifier.fillMaxWidth().padding(20.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                Text("Código da sala", style = MaterialTheme.typography.labelLarge)
                Text(
                    estado.codigo,
                    fontSize = 44.sp,
                    fontWeight = FontWeight.Black,
                    letterSpacing = 8.sp,
                )
                Text("${estado.totalPerguntas} perguntas", style = MaterialTheme.typography.bodyMedium)
            }
        }

        if (papel == Papel.ANFITRIAO) {
            Text("Peça aos jogadores que entrem com este código.", style = MaterialTheme.typography.bodyLarge)
            BotaoComCarregamento(
                texto = if (estado.totalJogadores == 0) "Aguardando jogadores…" else "Iniciar partida",
                carregando = acaoEmAndamento,
                habilitado = estado.totalJogadores > 0,
                onClick = onIniciar,
            )
        } else {
            Text("Você está na sala! Aguardando o anfitrião iniciar…", style = MaterialTheme.typography.bodyLarge)
            LinearProgressIndicator(Modifier.fillMaxWidth())
        }

        Text(
            "Jogadores na sala: ${estado.totalJogadores}",
            style = MaterialTheme.typography.titleMedium,
            modifier = Modifier.fillMaxWidth(),
        )
        LazyColumn(Modifier.fillMaxWidth()) {
            items(estado.jogadores, key = { it.apelido }) { jogador ->
                ListItem(
                    headlineContent = { Text(jogador.apelido) },
                    leadingContent = { Icon(Icons.Filled.Person, contentDescription = null) },
                )
            }
        }
    }
}
