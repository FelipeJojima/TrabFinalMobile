package br.edu.quizmultiplayer

import android.app.Application
import br.edu.quizmultiplayer.di.AppContainer

class QuizApplication : Application() {

    lateinit var container: AppContainer
        private set

    override fun onCreate() {
        super.onCreate()
        container = AppContainer(this)
    }
}
