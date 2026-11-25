package br.edu.quizmultiplayer.ui.entrar;

import androidx.lifecycle.LiveData;
import androidx.lifecycle.MutableLiveData;
import androidx.lifecycle.ViewModel;
import br.edu.quizmultiplayer.data.repository.SalaRepository;
import br.edu.quizmultiplayer.util.Evento;

public class EntrarSalaViewModel extends ViewModel {

    static final int TAMANHO_CODIGO = 6;
    private static final int TAMANHO_MINIMO_APELIDO = 2;

    private final SalaRepository repository;
    private final MutableLiveData<Boolean> carregando = new MutableLiveData<>(false);
    private final MutableLiveData<String> erro = new MutableLiveData<>();
    private final MutableLiveData<Evento<String>> salaConfirmada = new MutableLiveData<>();

    public EntrarSalaViewModel(SalaRepository repository) {
        this.repository = repository;
    }

    public LiveData<Boolean> getCarregando() { return carregando; }
    public LiveData<String> getErro() { return erro; }
    public LiveData<Evento<String>> getSalaConfirmada() { return salaConfirmada; }

    public void entrar(String codigo, String apelido) {
        String codigoLimpo = codigo.trim();
        if (codigoLimpo.length() != TAMANHO_CODIGO) {
            erro.setValue("O código da sala tem " + TAMANHO_CODIGO + " caracteres.");
            return;
        }
        if (apelido.trim().length() < TAMANHO_MINIMO_APELIDO) {
            erro.setValue("O apelido precisa ter ao menos " + TAMANHO_MINIMO_APELIDO + " caracteres.");
            return;
        }
        carregando.setValue(true);
        erro.setValue(null);
        repository.entrar(codigoLimpo, apelido, resultado -> {
            carregando.setValue(false);
            if (resultado.isSucesso()) {
                salaConfirmada.setValue(new Evento<>(resultado.getDados().getCodigo()));
            } else {
                erro.setValue(resultado.getMensagemErro());
            }
        });
    }
}
