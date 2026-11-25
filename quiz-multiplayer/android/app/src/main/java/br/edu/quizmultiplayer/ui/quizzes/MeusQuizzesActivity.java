package br.edu.quizmultiplayer.ui.quizzes;

import android.content.Intent;
import android.os.Bundle;
import android.view.View;
import androidx.appcompat.app.AppCompatActivity;
import androidx.lifecycle.ViewModelProvider;
import androidx.recyclerview.widget.LinearLayoutManager;
import br.edu.quizmultiplayer.QuizApplication;
import br.edu.quizmultiplayer.R;
import br.edu.quizmultiplayer.data.remote.modelo.QuizResumo;
import br.edu.quizmultiplayer.databinding.ActivityMeusQuizzesBinding;
import br.edu.quizmultiplayer.di.AppContainer;
import br.edu.quizmultiplayer.ui.auth.LoginActivity;
import br.edu.quizmultiplayer.ui.editor.EditarQuizActivity;
import br.edu.quizmultiplayer.ui.partida.Papel;
import br.edu.quizmultiplayer.ui.partida.PartidaActivity;
import br.edu.quizmultiplayer.util.FabricaViewModel;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import com.google.android.material.snackbar.Snackbar;
import java.util.List;

public class MeusQuizzesActivity extends AppCompatActivity implements QuizzesAdapter.Acoes {

    private ActivityMeusQuizzesBinding binding;
    private MeusQuizzesViewModel viewModel;
    private QuizzesAdapter adapter;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        binding = ActivityMeusQuizzesBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());

        AppContainer container = QuizApplication.container(this);
        viewModel = new ViewModelProvider(this, FabricaViewModel.de(MeusQuizzesViewModel.class,
                () -> new MeusQuizzesViewModel(container.getQuizRepository(), container.getSalaRepository(),
                        container.getAuthRepository())))
                .get(MeusQuizzesViewModel.class);

        adapter = new QuizzesAdapter(this);
        binding.lista.setLayoutManager(new LinearLayoutManager(this));
        binding.lista.setAdapter(adapter);

        binding.toolbar.setNavigationOnClickListener(v -> finish());
        binding.toolbar.setOnMenuItemClickListener(item -> {
            if (item.getItemId() == R.id.acao_sair) {
                viewModel.sair();
                return true;
            }
            return false;
        });
        binding.btnNovoQuiz.setOnClickListener(v -> startActivity(EditarQuizActivity.criarIntent(this, null)));
        binding.btnTentarNovamente.setOnClickListener(v -> viewModel.carregar());

        observarViewModel();
    }

    /** Recarrega sempre que a tela volta a aparecer (por exemplo, depois de editar um quiz). */
    @Override
    protected void onStart() {
        super.onStart();
        viewModel.carregar();
    }

    private void observarViewModel() {
        viewModel.getQuizzes().observe(this, quizzes -> {
            adapter.submitList(quizzes);
            atualizarVisibilidade();
        });
        viewModel.getCarregando().observe(this, carregando -> atualizarVisibilidade());
        viewModel.getErroCarregamento().observe(this, erro -> atualizarVisibilidade());
        viewModel.getProcessando().observe(this, processando -> {
            binding.progressoAcao.setVisibility(processando ? View.VISIBLE : View.GONE);
            adapter.setHabilitado(!processando);
        });
        viewModel.getMensagem().observe(this, evento -> {
            String texto = evento.consumir();
            if (texto != null) {
                Snackbar.make(binding.getRoot(), texto, Snackbar.LENGTH_LONG).show();
            }
        });
        viewModel.getSalaAberta().observe(this, evento -> {
            String codigo = evento.consumir();
            if (codigo != null) {
                startActivity(PartidaActivity.criarIntent(this, codigo, Papel.ANFITRIAO));
            }
        });
        viewModel.getSessaoEncerrada().observe(this, evento -> {
            if (evento.consumir() != null) {
                startActivity(new Intent(this, LoginActivity.class));
                finish();
            }
        });
    }

    private void atualizarVisibilidade() {
        List<QuizResumo> quizzes = viewModel.getQuizzes().getValue();
        boolean vazio = quizzes == null || quizzes.isEmpty();
        boolean carregando = Boolean.TRUE.equals(viewModel.getCarregando().getValue());
        String erro = viewModel.getErroCarregamento().getValue();
        boolean mostrarErro = !carregando && erro != null && vazio;

        binding.carregando.setVisibility(carregando ? View.VISIBLE : View.GONE);
        binding.painelErro.setVisibility(mostrarErro ? View.VISIBLE : View.GONE);
        binding.textoErro.setText(erro);
        binding.textoVazio.setVisibility(!carregando && !mostrarErro && vazio ? View.VISIBLE : View.GONE);
        binding.lista.setVisibility(vazio ? View.GONE : View.VISIBLE);
    }

    @Override
    public void abrirSala(QuizResumo quiz) {
        viewModel.abrirSala(quiz.getId());
    }

    @Override
    public void editar(QuizResumo quiz) {
        startActivity(EditarQuizActivity.criarIntent(this, quiz.getId()));
    }

    @Override
    public void excluir(QuizResumo quiz) {
        new MaterialAlertDialogBuilder(this)
                .setTitle(R.string.quizzes_excluir_titulo)
                .setMessage(getString(R.string.quizzes_excluir_mensagem, quiz.getTitulo()))
                .setPositiveButton(R.string.quizzes_excluir, (dialogo, botao) -> viewModel.excluir(quiz.getId()))
                .setNegativeButton(R.string.cancelar, null)
                .show();
    }
}
