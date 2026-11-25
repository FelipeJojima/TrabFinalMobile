package br.edu.quizmultiplayer.ui.auth;

import android.content.Intent;
import android.os.Bundle;
import android.view.View;
import androidx.appcompat.app.AppCompatActivity;
import androidx.lifecycle.ViewModelProvider;
import br.edu.quizmultiplayer.QuizApplication;
import br.edu.quizmultiplayer.R;
import br.edu.quizmultiplayer.databinding.ActivityLoginBinding;
import br.edu.quizmultiplayer.ui.quizzes.MeusQuizzesActivity;
import br.edu.quizmultiplayer.util.FabricaViewModel;

/** Login e cadastro de anfitrião na mesma tela, alternando o modo. */
public class LoginActivity extends AppCompatActivity {

    private ActivityLoginBinding binding;
    private AuthViewModel viewModel;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        binding = ActivityLoginBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());

        viewModel = new ViewModelProvider(this, FabricaViewModel.de(AuthViewModel.class,
                () -> new AuthViewModel(QuizApplication.container(this).getAuthRepository())))
                .get(AuthViewModel.class);

        binding.toolbar.setNavigationOnClickListener(v -> finish());
        binding.btnAlternarModo.setOnClickListener(v -> viewModel.alternarModo());
        binding.btnEnviar.setOnClickListener(v -> viewModel.enviar(
                textoDe(binding.campoNome.getText()),
                textoDe(binding.campoEmail.getText()),
                textoDe(binding.campoSenha.getText())));

        viewModel.getModoCadastro().observe(this, this::aplicarModo);
        viewModel.getCarregando().observe(this, carregando -> {
            binding.btnEnviar.setEnabled(!carregando);
            binding.progresso.setVisibility(carregando ? View.VISIBLE : View.GONE);
        });
        viewModel.getErro().observe(this, erro -> {
            binding.textoErro.setText(erro);
            binding.textoErro.setVisibility(erro == null ? View.GONE : View.VISIBLE);
        });
        viewModel.getAutenticado().observe(this, evento -> {
            if (evento.consumir() != null) {
                startActivity(new Intent(this, MeusQuizzesActivity.class));
                finish();
            }
        });
    }

    private void aplicarModo(boolean cadastro) {
        binding.toolbar.setTitle(cadastro ? R.string.login_titulo_cadastro : R.string.login_titulo_entrar);
        binding.layoutNome.setVisibility(cadastro ? View.VISIBLE : View.GONE);
        binding.btnEnviar.setText(cadastro ? R.string.login_criar_conta : R.string.login_entrar);
        binding.btnAlternarModo.setText(cadastro ? R.string.login_ir_para_login : R.string.login_ir_para_cadastro);
        binding.textoDicaDemo.setVisibility(cadastro ? View.GONE : View.VISIBLE);
    }

    private static String textoDe(CharSequence texto) {
        return texto == null ? "" : texto.toString();
    }
}
