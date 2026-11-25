package br.edu.quizmultiplayer.ui.quizzes;

import androidx.lifecycle.LiveData;
import androidx.lifecycle.MutableLiveData;
import androidx.lifecycle.ViewModel;
import br.edu.quizmultiplayer.data.Resultado;
import br.edu.quizmultiplayer.data.RetornoApi;
import br.edu.quizmultiplayer.data.remote.modelo.QuizResumo;
import br.edu.quizmultiplayer.data.repository.AuthRepository;
import br.edu.quizmultiplayer.data.repository.QuizRepository;
import br.edu.quizmultiplayer.data.repository.SalaRepository;
import br.edu.quizmultiplayer.util.Evento;
import java.util.Collections;
import java.util.List;
import java.util.function.Consumer;

public class MeusQuizzesViewModel extends ViewModel {

    private static final int HTTP_NAO_AUTORIZADO = 401;

    private final QuizRepository quizRepository;
    private final SalaRepository salaRepository;
    private final AuthRepository authRepository;

    private final MutableLiveData<List<QuizResumo>> quizzes = new MutableLiveData<>(Collections.emptyList());
    private final MutableLiveData<Boolean> carregando = new MutableLiveData<>(true);
    private final MutableLiveData<String> erroCarregamento = new MutableLiveData<>();
    private final MutableLiveData<Boolean> processando = new MutableLiveData<>(false);
    private final MutableLiveData<Evento<String>> mensagem = new MutableLiveData<>();
    private final MutableLiveData<Evento<String>> salaAberta = new MutableLiveData<>();
    private final MutableLiveData<Evento<Boolean>> sessaoEncerrada = new MutableLiveData<>();

    public MeusQuizzesViewModel(QuizRepository quizRepository, SalaRepository salaRepository,
                                AuthRepository authRepository) {
        this.quizRepository = quizRepository;
        this.salaRepository = salaRepository;
        this.authRepository = authRepository;
    }

    public LiveData<List<QuizResumo>> getQuizzes() { return quizzes; }
    public LiveData<Boolean> getCarregando() { return carregando; }
    public LiveData<String> getErroCarregamento() { return erroCarregamento; }
    public LiveData<Boolean> getProcessando() { return processando; }
    public LiveData<Evento<String>> getMensagem() { return mensagem; }
    public LiveData<Evento<String>> getSalaAberta() { return salaAberta; }
    public LiveData<Evento<Boolean>> getSessaoEncerrada() { return sessaoEncerrada; }

    public void carregar() {
        List<QuizResumo> atuais = quizzes.getValue();
        carregando.setValue(atuais == null || atuais.isEmpty());
        erroCarregamento.setValue(null);
        quizRepository.listar(resultado -> {
            carregando.setValue(false);
            if (resultado.isSucesso()) {
                quizzes.setValue(resultado.getDados());
            } else {
                tratarErro(resultado);
                erroCarregamento.setValue(resultado.getMensagemErro());
            }
        });
    }

    public void abrirSala(long quizId) {
        executar(fim -> salaRepository.criar(quizId, resultado -> {
            fim.run();
            if (resultado.isSucesso()) {
                salaAberta.setValue(new Evento<>(resultado.getDados().getCodigo()));
            } else {
                tratarErro(resultado);
            }
        }));
    }

    public void excluir(long quizId) {
        executar(fim -> quizRepository.excluir(quizId, recarregarComMensagem(fim, "Quiz excluído.")));
    }

    public void sair() {
        authRepository.sair();
        sessaoEncerrada.setValue(new Evento<>(true));
    }

    /** Executa uma ação por vez; a ação chama o Runnable recebido quando terminar. */
    private void executar(Consumer<Runnable> acao) {
        if (Boolean.TRUE.equals(processando.getValue())) {
            return;
        }
        processando.setValue(true);
        acao.accept(() -> processando.setValue(false));
    }

    private <T> RetornoApi<T> recarregarComMensagem(Runnable fim, String textoDeSucesso) {
        return resultado -> {
            fim.run();
            if (resultado.isSucesso()) {
                mensagem.setValue(new Evento<>(textoDeSucesso));
                carregar();
            } else {
                tratarErro(resultado);
            }
        };
    }

    /** Token expirado leva de volta ao login; os demais erros viram mensagem. */
    private void tratarErro(Resultado<?> resultado) {
        if (resultado.temCodigoHttp(HTTP_NAO_AUTORIZADO)) {
            authRepository.sair();
            sessaoEncerrada.setValue(new Evento<>(true));
        } else {
            mensagem.setValue(new Evento<>(resultado.getMensagemErro()));
        }
    }
}
