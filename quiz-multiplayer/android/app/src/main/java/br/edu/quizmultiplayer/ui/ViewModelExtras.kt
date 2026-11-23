package br.edu.quizmultiplayer.ui

import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewmodel.CreationExtras
import br.edu.quizmultiplayer.QuizApplication
import br.edu.quizmultiplayer.di.AppContainer

/** Dá às fábricas de ViewModel acesso ao container de dependências. */
fun CreationExtras.appContainer(): AppContainer =
    (this[ViewModelProvider.AndroidViewModelFactory.APPLICATION_KEY] as QuizApplication).container
