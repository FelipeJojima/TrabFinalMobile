package br.edu.quizmultiplayer.ui.auth;

import androidx.lifecycle.LiveData;
import androidx.lifecycle.MutableLiveData;
import androidx.lifecycle.ViewModel;
import br.edu.quizmultiplayer.data.RetornoApi;
import br.edu.quizmultiplayer.data.remote.modelo.TokenResponse;
import br.edu.quizmultiplayer.data.repository.AuthRepository;
import br.edu.quizmultiplayer.util.Evento;

public class AuthViewModel extends ViewModel {

    private static final int TAMANHO_MINIMO_SENHA = 6;

    private final AuthRepository repository;
    private final MutableLiveData<Boolean> modoCadastro = new MutableLiveData<>(false);
    private final MutableLiveData<Boolean> carregando = new MutableLiveData<>(false);
    private final MutableLiveData<String> erro = new MutableLiveData<>();
    private final MutableLiveData<Evento<Boolean>> autenticado = new MutableLiveData<>();

    public AuthViewModel(AuthRepository repository) {
        this.repository = repository;
    }

    public LiveData<Boolean> getModoCadastro() { return modoCadastro; }
    public LiveData<Boolean> getCarregando() { return carregando; }
    public LiveData<String> getErro() { return erro; }
    public LiveData<Evento<Boolean>> getAutenticado() { return autenticado; }

    public void alternarModo() {
        modoCadastro.setValue(!isModoCadastro());
        erro.setValue(null);
    }

    public void limparErro() {
        erro.setValue(null);
    }

    public void enviar(String nome, String email, String senha) {
        boolean cadastro = isModoCadastro();
        String invalido = validar(cadastro, nome, email, senha);
        if (invalido != null) {
            erro.setValue(invalido);
            return;
        }
        carregando.setValue(true);
        erro.setValue(null);
        RetornoApi<TokenResponse> aoConcluir = resultado -> {
            carregando.setValue(false);
            if (resultado.isSucesso()) {
                autenticado.setValue(new Evento<>(true));
            } else {
                erro.setValue(resultado.getMensagemErro());
            }
        };
        if (cadastro) {
            repository.cadastrar(nome, email, senha, aoConcluir);
        } else {
            repository.entrar(email, senha, aoConcluir);
        }
    }

    static String validar(boolean cadastro, String nome, String email, String senha) {
        if (cadastro && nome.trim().isEmpty()) {
            return "Informe o seu nome.";
        }
        if (email.trim().isEmpty()) {
            return "Informe o e-mail.";
        }
        if (senha.length() < TAMANHO_MINIMO_SENHA) {
            return "A senha deve ter pelo menos " + TAMANHO_MINIMO_SENHA + " caracteres.";
        }
        return null;
    }

    private boolean isModoCadastro() {
        return Boolean.TRUE.equals(modoCadastro.getValue());
    }
}
