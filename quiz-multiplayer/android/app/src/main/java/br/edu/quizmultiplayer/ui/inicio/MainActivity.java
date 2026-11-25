package br.edu.quizmultiplayer.ui.inicio;

import android.content.Intent;
import android.os.Bundle;
import androidx.appcompat.app.AppCompatActivity;
import br.edu.quizmultiplayer.QuizApplication;
import br.edu.quizmultiplayer.databinding.ActivityMainBinding;
import br.edu.quizmultiplayer.ui.auth.LoginActivity;
import br.edu.quizmultiplayer.ui.entrar.EntrarSalaActivity;
import br.edu.quizmultiplayer.ui.quizzes.MeusQuizzesActivity;

/** Tela inicial: o usuário escolhe se vai jogar ou conduzir uma partida. */
public class MainActivity extends AppCompatActivity {

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        ActivityMainBinding binding = ActivityMainBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());

        binding.btnEntrarSala.setOnClickListener(v -> startActivity(new Intent(this, EntrarSalaActivity.class)));
        binding.btnSouAnfitriao.setOnClickListener(v -> {
            boolean logado = QuizApplication.container(this).getSessao().isAnfitriaoLogado();
            startActivity(new Intent(this, logado ? MeusQuizzesActivity.class : LoginActivity.class));
        });
    }
}
