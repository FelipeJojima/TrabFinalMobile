package br.edu.quizmultiplayer.ui.editor;

import androidx.lifecycle.LiveData;
import androidx.lifecycle.MutableLiveData;
import androidx.lifecycle.ViewModel;
import br.edu.quizmultiplayer.data.remote.modelo.QuizDetalhe;
import br.edu.quizmultiplayer.data.repository.QuizRepository;
import br.edu.quizmultiplayer.util.Evento;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * Mantém o formulário enquanto o quiz é editado, sobrevivendo à rotação da tela.
 * Os textos são atualizados a cada digitação, mas a tela só é reconstruída quando a
 * estrutura muda (perguntas carregadas, adicionadas ou removidas).
 */
public class EditarQuizViewModel extends ViewModel {

    private final QuizRepository repository;
    private final Long quizId;
    private final List<PerguntaForm> perguntas = new ArrayList<>();
    private long proximaChave;
    private String titulo = "";
    private String descricao = "";

    private final MutableLiveData<Integer> versaoDaEstrutura = new MutableLiveData<>(0);
    private final MutableLiveData<Boolean> carregando = new MutableLiveData<>(false);
    private final MutableLiveData<Boolean> salvando = new MutableLiveData<>(false);
    private final MutableLiveData<String> erro = new MutableLiveData<>();
    private final MutableLiveData<Evento<Boolean>> salvo = new MutableLiveData<>();

    public EditarQuizViewModel(QuizRepository repository, Long quizId) {
        this.repository = repository;
        this.quizId = quizId;
        if (quizId == null) {
            perguntas.add(new PerguntaForm(proximaChave++));
        } else {
            carregar(quizId);
        }
    }

    public boolean isNovo() { return quizId == null; }
    public String getTitulo() { return titulo; }
    public String getDescricao() { return descricao; }
    public List<PerguntaForm> getPerguntas() { return Collections.unmodifiableList(perguntas); }

    public LiveData<Integer> getVersaoDaEstrutura() { return versaoDaEstrutura; }
    public LiveData<Boolean> getCarregando() { return carregando; }
    public LiveData<Boolean> getSalvando() { return salvando; }
    public LiveData<String> getErro() { return erro; }
    public LiveData<Evento<Boolean>> getSalvo() { return salvo; }

    public void setTitulo(String titulo) { this.titulo = titulo; }
    public void setDescricao(String descricao) { this.descricao = descricao; }

    public void adicionarPergunta() {
        perguntas.add(new PerguntaForm(proximaChave++));
        estruturaMudou();
    }

    public void removerPergunta(long chave) {
        if (perguntas.size() > 1 && perguntas.removeIf(p -> p.getChave() == chave)) {
            estruturaMudou();
        }
    }

    public void salvar() {
        String invalido = QuizFormulario.validar(titulo, perguntas);
        if (invalido != null) {
            erro.setValue(invalido);
            return;
        }
        erro.setValue(null);
        salvando.setValue(true);
        repository.salvar(quizId, QuizFormulario.paraRequest(titulo, descricao, perguntas), resultado -> {
            salvando.setValue(false);
            if (resultado.isSucesso()) {
                salvo.setValue(new Evento<>(true));
            } else {
                erro.setValue(resultado.getMensagemErro());
            }
        });
    }

    private void carregar(long id) {
        carregando.setValue(true);
        repository.buscar(id, resultado -> {
            carregando.setValue(false);
            if (!resultado.isSucesso()) {
                erro.setValue(resultado.getMensagemErro());
                return;
            }
            QuizDetalhe quiz = resultado.getDados();
            titulo = quiz.getTitulo();
            descricao = quiz.getDescricao() == null ? "" : quiz.getDescricao();
            perguntas.clear();
            perguntas.addAll(QuizFormulario.paraFormulario(quiz, () -> proximaChave++));
            estruturaMudou();
        });
    }

    private void estruturaMudou() {
        Integer atual = versaoDaEstrutura.getValue();
        versaoDaEstrutura.setValue(atual == null ? 1 : atual + 1);
    }
}
