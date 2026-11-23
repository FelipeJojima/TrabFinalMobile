package br.edu.quizmultiplayer

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import br.edu.quizmultiplayer.ui.navigation.AppNavHost
import br.edu.quizmultiplayer.ui.theme.QuizTheme

class MainActivity : ComponentActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            QuizTheme {
                AppNavHost()
            }
        }
    }
}
