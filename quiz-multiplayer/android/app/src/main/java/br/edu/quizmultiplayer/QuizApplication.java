package br.edu.quizmultiplayer;

import android.app.Application;
import android.content.Context;
import br.edu.quizmultiplayer.di.AppContainer;

public class QuizApplication extends Application {

    private AppContainer container;

    @Override
    public void onCreate() {
        super.onCreate();
        container = new AppContainer(this);
    }

    /** Atalho para as telas obterem as dependências compartilhadas. */
    public static AppContainer container(Context context) {
        return ((QuizApplication) context.getApplicationContext()).container;
    }
}
