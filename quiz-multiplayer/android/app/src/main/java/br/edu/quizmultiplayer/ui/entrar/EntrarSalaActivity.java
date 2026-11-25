package br.edu.quizmultiplayer.ui.entrar;

import android.os.Bundle;
import android.text.InputFilter;
import android.view.View;
import androidx.appcompat.app.AppCompatActivity;
import androidx.lifecycle.ViewModelProvider;
import br.edu.quizmultiplayer.QuizApplication;
import br.edu.quizmultiplayer.databinding.ActivityEntrarSalaBinding;
import br.edu.quizmultiplayer.ui.partida.Papel;
import br.edu.quizmultiplayer.ui.partida.PartidaActivity;
import br.edu.quizmultiplayer.util.FabricaViewModel;

public class EntrarSalaActivity extends AppCompatActivity {

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        ActivityEntrarSalaBinding binding = ActivityEntrarSalaBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());

        EntrarSalaViewModel viewModel = new ViewModelProvider(this, FabricaViewModel.de(EntrarSalaViewModel.class,
                () -> new EntrarSalaViewModel(QuizApplication.container(this).getSalaRepository())))
                .get(EntrarSalaViewModel.class);

        // O código aparece sempre em maiúsculas, como na tela do anfitrião.
        binding.campoCodigo.setFilters(new InputFilter[]{
                new InputFilter.AllCaps(), new InputFilter.LengthFilter(EntrarSalaViewModel.TAMANHO_CODIGO)});

        binding.toolbar.setNavigationOnClickListener(v -> finish());
        binding.btnEntrar.setOnClickListener(v -> viewModel.entrar(
                String.valueOf(binding.campoCodigo.getText()),
                String.valueOf(binding.campoApelido.getText())));

        viewModel.getCarregando().observe(this, carregando -> {
            binding.btnEntrar.setEnabled(!carregando);
            binding.progresso.setVisibility(carregando ? View.VISIBLE : View.GONE);
        });
        viewModel.getErro().observe(this, erro -> {
            binding.textoErro.setText(erro);
            binding.textoErro.setVisibility(erro == null ? View.GONE : View.VISIBLE);
        });
        viewModel.getSalaConfirmada().observe(this, evento -> {
            String codigo = evento.consumir();
            if (codigo != null) {
                startActivity(PartidaActivity.criarIntent(this, codigo, Papel.JOGADOR));
                finish();
            }
        });
    }
}
