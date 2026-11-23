package br.edu.quizmultiplayer.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

private val CoresClaras = lightColorScheme(
    primary = Color(0xFF4A2FBD),
    onPrimary = Color.White,
    primaryContainer = Color(0xFFE5DEFF),
    onPrimaryContainer = Color(0xFF1A0063),
    secondary = Color(0xFF0F7B6C),
    tertiary = Color(0xFFB4570C),
)

private val CoresEscuras = darkColorScheme(
    primary = Color(0xFFC9BEFF),
    onPrimary = Color(0xFF2A0D8F),
    primaryContainer = Color(0xFF3B1FA6),
    onPrimaryContainer = Color(0xFFE5DEFF),
    secondary = Color(0xFF7ED8C8),
    tertiary = Color(0xFFFFB68A),
)

@Composable
fun QuizTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = if (isSystemInDarkTheme()) CoresEscuras else CoresClaras,
        content = content,
    )
}

/** Cada alternativa tem cor e letra próprias, facilitando a leitura rápida durante o jogo. */
object CoresAlternativas {
    private val cores = listOf(
        Color(0xFFD63A4F),
        Color(0xFF2B6CC4),
        Color(0xFFC98A00),
        Color(0xFF2E8B3E),
    )
    private val letras = listOf("A", "B", "C", "D")

    fun cor(indice: Int): Color = cores[indice % cores.size]
    fun letra(indice: Int): String = letras[indice % letras.size]

    val acerto = Color(0xFF2E8B3E)
    val erro = Color(0xFFD63A4F)
}
