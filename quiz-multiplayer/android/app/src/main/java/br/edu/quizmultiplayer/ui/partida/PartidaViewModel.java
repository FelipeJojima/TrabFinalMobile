package br.edu.quizmultiplayer.ui.partida;

import android.os.Handler;
import android.os.Looper;
import android.os.SystemClock;
import androidx.lifecycle.LiveData;
import androidx.lifecycle.MutableLiveData;
import androidx.lifecycle.ViewModel;
import br.edu.quizmultiplayer.data.Resultado;
import br.edu.quizmultiplayer.data.RetornoApi;
import br.edu.quizmultiplayer.data.remote.modelo.EstadoSala;
import br.edu.quizmultiplayer.data.remote.modelo.JogadorResumo;
import br.edu.quizmultiplayer.data.remote.modelo.PerguntaPartida;
import br.edu.quizmultiplayer.data.remote.modelo.StatusSala;
import br.edu.quizmultiplayer.data.repository.SalaRepository;
import br.edu.quizmultiplayer.util.Evento;
import java.util.Collections;
import java.util.List;
import java.util.Objects;
import java.util.function.Consumer;

/**
 * Mantém a tela sincronizada com o servidor por polling: consulta o estado da sala a cada
 * segundo enquanto a tela está visível. O servidor é quem decide o andamento do jogo.
 */
public class PartidaViewModel extends ViewModel {

    private static final long INTERVALO_POLLING_MS = 1_000L;
    private static final int HTTP_CONFLITO = 409;
    /**
     * Uma falha isolada no polling é corrigida pela consulta seguinte, um segundo depois, e não
     * merece alarme. O aviso de conexão instável só aparece depois de falhas seguidas.
     */
    private static final int FALHAS_ATE_AVISAR = 3;

    private final String codigo;
    private final Papel papel;
    private final SalaRepository repository;
    private final Handler handler = new Handler(Looper.getMainLooper());

    private final MutableLiveData<EstadoSala> estado = new MutableLiveData<>();
    private final MutableLiveData<Long> alternativaEnviadaId = new MutableLiveData<>();
    private final MutableLiveData<List<JogadorResumo>> rankingFinal = new MutableLiveData<>(Collections.emptyList());
    private final MutableLiveData<String> erroConexao = new MutableLiveData<>();
    private final MutableLiveData<Boolean> acaoEmAndamento = new MutableLiveData<>(false);
    private final MutableLiveData<Evento<String>> mensagem = new MutableLiveData<>();

    /** Momento (relógio do aparelho) em que o último estado chegou; base da contagem regressiva. */
    private long recebidoEmMs;
    /**
     * Muda a cada início ou parada do polling. Uma resposta que chega depois de a tela ter
     * parado (ou reiniciado, ao girar o aparelho) é descartada, evitando dois ciclos ao mesmo tempo.
     */
    private int cicloDePolling;
    private boolean atualizando;
    private int falhasSeguidas;

    public PartidaViewModel(String codigo, Papel papel, SalaRepository repository) {
        this.codigo = codigo;
        this.papel = papel;
        this.repository = repository;
    }

    public String getCodigo() { return codigo; }
    public Papel getPapel() { return papel; }
    public long getRecebidoEmMs() { return recebidoEmMs; }
    public LiveData<EstadoSala> getEstado() { return estado; }
    public LiveData<Long> getAlternativaEnviadaId() { return alternativaEnviadaId; }
    public LiveData<List<JogadorResumo>> getRankingFinal() { return rankingFinal; }
    public LiveData<String> getErroConexao() { return erroConexao; }
    public LiveData<Boolean> getAcaoEmAndamento() { return acaoEmAndamento; }
    public LiveData<Evento<String>> getMensagem() { return mensagem; }

    // ---------------------------------------------------------------- polling

    public void iniciarAtualizacao() {
        if (atualizando) {
            return;
        }
        atualizando = true;
        consultarEstado(++cicloDePolling);
    }

    public void pararAtualizacao() {
        atualizando = false;
        cicloDePolling++;
        handler.removeCallbacksAndMessages(null);
    }

    private void consultarEstado(int ciclo) {
        repository.obterEstado(codigo, papel == Papel.JOGADOR, resultado -> {
            if (ciclo != cicloDePolling) {
                return;
            }
            aplicarConsulta(resultado);
            if (statusAtual() == StatusSala.FINALIZADA) {
                atualizando = false;
                carregarRankingFinal();
                return;
            }
            handler.postDelayed(() -> consultarEstado(ciclo), INTERVALO_POLLING_MS);
        });
    }

    /** Consulta avulsa, usada depois de uma ação, sem interferir no ciclo de polling. */
    private void consultarUmaVez() {
        repository.obterEstado(codigo, papel == Papel.JOGADOR, this::aplicarConsulta);
    }

    private void aplicarConsulta(Resultado<EstadoSala> resultado) {
        if (resultado.isSucesso()) {
            falhasSeguidas = 0;
            aplicarEstado(resultado.getDados());
        } else if (++falhasSeguidas >= FALHAS_ATE_AVISAR) {
            erroConexao.setValue(resultado.getMensagemErro());
        }
    }

    private void aplicarEstado(EstadoSala novo) {
        if (!Objects.equals(idDaPergunta(estado.getValue()), idDaPergunta(novo))) {
            alternativaEnviadaId.setValue(null); // nova pergunta: o jogador pode responder de novo
        }
        recebidoEmMs = SystemClock.elapsedRealtime();
        erroConexao.setValue(null);
        estado.setValue(novo);
    }

    // ---------------------------------------------------------------- jogador

    public void responder(long alternativaId) {
        EstadoSala atual = estado.getValue();
        boolean podeResponder = papel == Papel.JOGADOR
                && atual != null
                && atual.getStatus() == StatusSala.PERGUNTA_ATIVA
                && atual.getMinhaResposta() == null
                && alternativaEnviadaId.getValue() == null;
        if (!podeResponder) {
            return;
        }
        // Mostra a escolha na hora, antes da confirmação do servidor.
        alternativaEnviadaId.setValue(alternativaId);
        repository.responder(codigo, alternativaId, resultado -> {
            if (resultado.isSucesso()) {
                consultarUmaVez();
                return;
            }
            mensagem.setValue(new Evento<>(resultado.getMensagemErro()));
            // 409 = já respondida: mantém a escolha. Outros erros liberam uma nova tentativa.
            if (!resultado.temCodigoHttp(HTTP_CONFLITO)) {
                alternativaEnviadaId.setValue(null);
            }
        });
    }

    // ---------------------------------------------------------------- anfitrião

    public void iniciarPartida() {
        acaoDoAnfitriao(retorno -> repository.iniciar(codigo, retorno));
    }

    /**
     * Encerra a pergunta antes do tempo. Depois disso a partida segue pelo relógio do servidor:
     * o resultado fica alguns segundos na tela de todos e a próxima pergunta abre sozinha.
     */
    public void encerrarPergunta() {
        acaoDoAnfitriao(retorno -> repository.encerrarPergunta(codigo, retorno));
    }

    private void acaoDoAnfitriao(Consumer<RetornoApi<EstadoSala>> acao) {
        if (papel != Papel.ANFITRIAO || Boolean.TRUE.equals(acaoEmAndamento.getValue())) {
            return;
        }
        acaoEmAndamento.setValue(true);
        acao.accept(resultado -> {
            acaoEmAndamento.setValue(false);
            if (resultado.isSucesso()) {
                aplicarEstado(resultado.getDados());
                if (statusAtual() == StatusSala.FINALIZADA) {
                    carregarRankingFinal();
                }
            } else {
                mensagem.setValue(new Evento<>(resultado.getMensagemErro()));
                consultarUmaVez();
            }
        });
    }

    // ---------------------------------------------------------------- auxiliares

    private void carregarRankingFinal() {
        repository.ranking(codigo, resultado -> {
            if (resultado.isSucesso()) {
                rankingFinal.setValue(resultado.getDados());
            }
        });
    }

    private StatusSala statusAtual() {
        EstadoSala atual = estado.getValue();
        return atual == null ? null : atual.getStatus();
    }

    private static Long idDaPergunta(EstadoSala estadoSala) {
        if (estadoSala == null) {
            return null;
        }
        PerguntaPartida pergunta = estadoSala.getPergunta();
        return pergunta == null ? null : pergunta.getId();
    }

    @Override
    protected void onCleared() {
        pararAtualizacao();
    }
}
