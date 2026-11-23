package br.edu.quizmultiplayer.ui.navigation

import androidx.compose.runtime.Composable
import androidx.compose.ui.platform.LocalContext
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import br.edu.quizmultiplayer.QuizApplication
import br.edu.quizmultiplayer.ui.auth.LoginScreen
import br.edu.quizmultiplayer.ui.editor.EditarQuizScreen
import br.edu.quizmultiplayer.ui.entrar.EntrarSalaScreen
import br.edu.quizmultiplayer.ui.inicio.InicioScreen
import br.edu.quizmultiplayer.ui.partida.PartidaScreen
import br.edu.quizmultiplayer.ui.quizzes.MeusQuizzesScreen

enum class Papel { ANFITRIAO, JOGADOR }

object Rotas {
    const val INICIO = "inicio"
    const val LOGIN = "login"
    const val QUIZZES = "quizzes"
    const val EDITAR_QUIZ = "quiz/{quizId}"
    const val ENTRAR_SALA = "entrar"
    const val PARTIDA = "partida/{codigo}/{papel}"

    const val QUIZ_NOVO = -1L

    fun editarQuiz(quizId: Long?) = "quiz/${quizId ?: QUIZ_NOVO}"
    fun partida(codigo: String, papel: Papel) = "partida/$codigo/${papel.name}"
}

@Composable
fun AppNavHost() {
    val navController = rememberNavController()
    val sessao = (LocalContext.current.applicationContext as QuizApplication).container.sessao

    NavHost(navController = navController, startDestination = Rotas.INICIO) {
        composable(Rotas.INICIO) {
            InicioScreen(
                onEntrarSala = { navController.navigate(Rotas.ENTRAR_SALA) },
                onSouAnfitriao = {
                    navController.navigate(if (sessao.anfitriaoLogado) Rotas.QUIZZES else Rotas.LOGIN)
                },
            )
        }
        composable(Rotas.LOGIN) {
            LoginScreen(
                onVoltar = { navController.popBackStack() },
                onAutenticado = {
                    navController.navigate(Rotas.QUIZZES) { popUpTo(Rotas.LOGIN) { inclusive = true } }
                },
            )
        }
        composable(Rotas.QUIZZES) {
            MeusQuizzesScreen(
                onVoltar = { navController.popBackStack() },
                onNovoQuiz = { navController.navigate(Rotas.editarQuiz(null)) },
                onEditarQuiz = { id -> navController.navigate(Rotas.editarQuiz(id)) },
                onSalaAberta = { codigo -> navController.navigate(Rotas.partida(codigo, Papel.ANFITRIAO)) },
                onSessaoEncerrada = {
                    navController.navigate(Rotas.LOGIN) { popUpTo(Rotas.QUIZZES) { inclusive = true } }
                },
            )
        }
        composable(
            route = Rotas.EDITAR_QUIZ,
            arguments = listOf(navArgument("quizId") { type = NavType.LongType }),
        ) {
            EditarQuizScreen(onVoltar = { navController.popBackStack() })
        }
        composable(Rotas.ENTRAR_SALA) {
            EntrarSalaScreen(
                onVoltar = { navController.popBackStack() },
                onEntrou = { codigo ->
                    navController.navigate(Rotas.partida(codigo, Papel.JOGADOR)) {
                        popUpTo(Rotas.ENTRAR_SALA) { inclusive = true }
                    }
                },
            )
        }
        composable(
            route = Rotas.PARTIDA,
            arguments = listOf(
                navArgument("codigo") { type = NavType.StringType },
                navArgument("papel") { type = NavType.StringType },
            ),
        ) {
            PartidaScreen(onSair = { navController.popBackStack() })
        }
    }
}
