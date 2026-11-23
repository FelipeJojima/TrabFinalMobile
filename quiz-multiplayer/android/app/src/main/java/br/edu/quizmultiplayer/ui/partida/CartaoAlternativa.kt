package br.edu.quizmultiplayer.ui.partida

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import br.edu.quizmultiplayer.data.remote.AlternativaPartida
import br.edu.quizmultiplayer.ui.theme.CoresAlternativas

enum class DestaqueAlternativa { NORMAL, ESCOLHIDA, APAGADA, CORRETA }

/** Grade 2x2 de alternativas (funciona também com 2 ou 3 alternativas). */
@Composable
fun GradeAlternativas(
    alternativas: List<AlternativaPartida>,
    conteudo: @Composable (indice: Int, alternativa: AlternativaPartida, modifier: Modifier) -> Unit,
) {
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        alternativas.chunked(2).forEachIndexed { linha, par ->
            Row(
                modifier = Modifier.fillMaxWidth().height(IntrinsicSize.Min),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                par.forEachIndexed { coluna, alternativa ->
                    conteudo(linha * 2 + coluna, alternativa, Modifier.weight(1f).fillMaxHeight())
                }
                if (par.size == 1) Spacer(Modifier.weight(1f))
            }
        }
    }
}

@Composable
fun CartaoAlternativa(
    indice: Int,
    texto: String,
    modifier: Modifier = Modifier,
    destaque: DestaqueAlternativa = DestaqueAlternativa.NORMAL,
    rodape: String? = null,
    onClick: (() -> Unit)? = null,
) {
    val cor = CoresAlternativas.cor(indice)
    val transparencia = if (destaque == DestaqueAlternativa.APAGADA) 0.35f else 1f
    val borda = when (destaque) {
        DestaqueAlternativa.ESCOLHIDA, DestaqueAlternativa.CORRETA -> BorderStroke(4.dp, MaterialTheme.colorScheme.onSurface)
        else -> null
    }
    Surface(
        color = cor,
        contentColor = Color.White,
        shape = RoundedCornerShape(16.dp),
        border = borda,
        modifier = modifier
            .defaultMinSize(minHeight = 88.dp)
            .alpha(transparencia)
            .let { if (onClick != null) it.clickable(onClick = onClick) else it },
    ) {
        Row(Modifier.padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
            Text(
                CoresAlternativas.letra(indice),
                style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.Black,
            )
            Column(Modifier.padding(start = 12.dp).weight(1f)) {
                Text(texto, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                rodape?.let { Text(it, style = MaterialTheme.typography.labelMedium) }
            }
            if (destaque == DestaqueAlternativa.CORRETA) {
                Icon(Icons.Filled.CheckCircle, contentDescription = "Alternativa correta")
            }
        }
    }
}
