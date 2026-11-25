package br.edu.quizmultiplayer.ui.editor;

import android.content.Context;
import android.content.Intent;
import android.os.Bundle;
import android.view.View;
import android.widget.EditText;
import android.widget.RadioButton;
import androidx.appcompat.app.AppCompatActivity;
import androidx.lifecycle.ViewModelProvider;
import br.edu.quizmultiplayer.QuizApplication;
import br.edu.quizmultiplayer.R;
import br.edu.quizmultiplayer.databinding.ActivityEditarQuizBinding;
import br.edu.quizmultiplayer.databinding.ItemPerguntaFormBinding;
import br.edu.quizmultiplayer.ui.partida.CoresAlternativas;
import br.edu.quizmultiplayer.util.AoAlterarTexto;
import br.edu.quizmultiplayer.util.FabricaViewModel;
import com.google.android.material.textfield.TextInputLayout;
import java.util.List;

public class EditarQuizActivity extends AppCompatActivity {

    private static final String EXTRA_QUIZ_ID = "quizId";

    private ActivityEditarQuizBinding binding;
    private EditarQuizViewModel viewModel;

    /** Abre o editor para um quiz existente ou, com quizId nulo, para um quiz novo. */
    public static Intent criarIntent(Context context, Long quizId) {
        Intent intent = new Intent(context, EditarQuizActivity.class);
        if (quizId != null) {
            intent.putExtra(EXTRA_QUIZ_ID, quizId.longValue());
        }
        return intent;
    }

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        binding = ActivityEditarQuizBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());

        Long quizId = getIntent().hasExtra(EXTRA_QUIZ_ID) ? getIntent().getLongExtra(EXTRA_QUIZ_ID, 0) : null;
        viewModel = new ViewModelProvider(this, FabricaViewModel.de(EditarQuizViewModel.class,
                () -> new EditarQuizViewModel(QuizApplication.container(this).getQuizRepository(), quizId)))
                .get(EditarQuizViewModel.class);

        binding.toolbar.setTitle(viewModel.isNovo() ? R.string.editor_novo : R.string.editor_editar);
        binding.toolbar.setNavigationOnClickListener(v -> finish());
        binding.toolbar.setOnMenuItemClickListener(item -> {
            if (item.getItemId() == R.id.acao_salvar) {
                viewModel.salvar();
                return true;
            }
            return false;
        });
        binding.btnAdicionarPergunta.setOnClickListener(v -> viewModel.adicionarPergunta());
        binding.campoTitulo.addTextChangedListener(AoAlterarTexto.observar(viewModel::setTitulo));
        binding.campoDescricao.addTextChangedListener(AoAlterarTexto.observar(viewModel::setDescricao));

        viewModel.getVersaoDaEstrutura().observe(this, versao -> reconstruirFormulario());
        viewModel.getCarregando().observe(this, carregando -> {
            binding.carregando.setVisibility(carregando ? View.VISIBLE : View.GONE);
            binding.rolagem.setVisibility(carregando ? View.INVISIBLE : View.VISIBLE);
        });
        viewModel.getSalvando().observe(this, salvando -> {
            binding.progressoSalvando.setVisibility(salvando ? View.VISIBLE : View.GONE);
            binding.toolbar.getMenu().findItem(R.id.acao_salvar).setEnabled(!salvando);
        });
        viewModel.getErro().observe(this, erro -> {
            binding.textoErro.setText(erro);
            binding.textoErro.setVisibility(erro == null ? View.GONE : View.VISIBLE);
            if (erro != null) {
                binding.rolagem.smoothScrollTo(0, 0);
            }
        });
        viewModel.getSalvo().observe(this, evento -> {
            if (evento.consumir() != null) {
                finish();
            }
        });
    }

    /** Recria os cartões de pergunta a partir do estado guardado no ViewModel. */
    private void reconstruirFormulario() {
        preencherSeDiferente(binding.campoTitulo, viewModel.getTitulo());
        preencherSeDiferente(binding.campoDescricao, viewModel.getDescricao());

        binding.containerPerguntas.removeAllViews();
        List<PerguntaForm> perguntas = viewModel.getPerguntas();
        for (int i = 0; i < perguntas.size(); i++) {
            binding.containerPerguntas.addView(criarCartao(i + 1, perguntas.get(i), perguntas.size() > 1));
        }
    }

    private View criarCartao(int numero, PerguntaForm pergunta, boolean podeRemover) {
        ItemPerguntaFormBinding cartao =
                ItemPerguntaFormBinding.inflate(getLayoutInflater(), binding.containerPerguntas, false);
        // Cada cartão repete os mesmos IDs; se o Android salvasse o estado deles, ao girar a tela
        // restauraria o mesmo texto em todas as perguntas. O estado verdadeiro fica no ViewModel.
        cartao.getRoot().setSaveFromParentEnabled(false);
        cartao.tituloPergunta.setText(getString(R.string.editor_pergunta_numero, numero));
        cartao.btnRemover.setVisibility(podeRemover ? View.VISIBLE : View.GONE);
        cartao.btnRemover.setOnClickListener(v -> viewModel.removerPergunta(pergunta.getChave()));

        // O texto é preenchido antes de registrar os observadores, para não disparar atualizações à toa.
        cartao.campoEnunciado.setText(pergunta.getEnunciado());
        cartao.campoEnunciado.addTextChangedListener(AoAlterarTexto.observar(pergunta::setEnunciado));
        cartao.campoTempo.setText(pergunta.getTempo());
        cartao.campoTempo.addTextChangedListener(AoAlterarTexto.observar(pergunta::setTempo));

        RadioButton[] radios = {cartao.radio0, cartao.radio1, cartao.radio2, cartao.radio3};
        EditText[] campos = {cartao.campoAlternativa0, cartao.campoAlternativa1, cartao.campoAlternativa2,
                cartao.campoAlternativa3};
        TextInputLayout[] rotulos = {cartao.layoutAlternativa0, cartao.layoutAlternativa1,
                cartao.layoutAlternativa2, cartao.layoutAlternativa3};

        for (int i = 0; i < PerguntaForm.MAX_ALTERNATIVAS; i++) {
            final int indice = i;
            rotulos[i].setHint(getString(R.string.editor_alternativa, CoresAlternativas.letra(i)));
            campos[i].setText(pergunta.getAlternativa(i));
            campos[i].addTextChangedListener(AoAlterarTexto.observar(texto -> pergunta.setAlternativa(indice, texto)));
            radios[i].setChecked(pergunta.getIndiceCorreta() == i);
            // Os botões ficam em linhas separadas, então a exclusividade é controlada aqui.
            radios[i].setOnClickListener(v -> {
                pergunta.setIndiceCorreta(indice);
                for (int j = 0; j < radios.length; j++) {
                    radios[j].setChecked(j == indice);
                }
            });
        }
        return cartao.getRoot();
    }

    private static void preencherSeDiferente(EditText campo, String valor) {
        if (!valor.equals(String.valueOf(campo.getText()))) {
            campo.setText(valor);
        }
    }
}
