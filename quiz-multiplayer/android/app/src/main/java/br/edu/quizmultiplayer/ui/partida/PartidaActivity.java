package br.edu.quizmultiplayer.ui.partida;

import android.content.Context;
import android.content.Intent;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.os.SystemClock;
import android.view.View;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.content.ContextCompat;
import androidx.lifecycle.ViewModelProvider;
import androidx.recyclerview.widget.LinearLayoutManager;
import br.edu.quizmultiplayer.QuizApplication;
import br.edu.quizmultiplayer.R;
import br.edu.quizmultiplayer.data.remote.modelo.EstadoSala;
import br.edu.quizmultiplayer.data.remote.modelo.JogadorResumo;
import br.edu.quizmultiplayer.data.remote.modelo.MinhaResposta;
import br.edu.quizmultiplayer.data.remote.modelo.PerguntaPartida;
import br.edu.quizmultiplayer.data.remote.modelo.StatusSala;
import br.edu.quizmultiplayer.databinding.ActivityPartidaBinding;
import br.edu.quizmultiplayer.databinding.ConteudoLobbyBinding;
import br.edu.quizmultiplayer.databinding.ConteudoPerguntaBinding;
import br.edu.quizmultiplayer.databinding.ConteudoRankingBinding;
import br.edu.quizmultiplayer.databinding.ConteudoResultadoBinding;
import br.edu.quizmultiplayer.util.FabricaViewModel;
import br.edu.quizmultiplayer.util.TempoUtils;
import com.google.android.material.snackbar.Snackbar;
import java.util.List;

/**
 * Tela da partida, para anfitrião e jogador. Mostra uma das quatro etapas (lobby, pergunta,
 * resultado, ranking) conforme o estado vindo do servidor.
 */
public class PartidaActivity extends AppCompatActivity {

    private static final String EXTRA_CODIGO = "codigo";
    private static final String EXTRA_PAPEL = "papel";
    private static final long INTERVALO_CRONOMETRO_MS = 100;
    private static final int TAMANHO_PLACAR = 5;
    private static final long AVISO_TEMPO_ACABANDO_MS = 5_000;
    private static final float TRANSPARENCIA_APAGADA = 0.35f;
    private static final int ESPESSURA_DESTAQUE_DP = 4;

    private ActivityPartidaBinding binding;
    private PartidaViewModel viewModel;
    private final JogadoresAdapter adapterLobby = new JogadoresAdapter(JogadoresAdapter.Modo.NOMES);
    private final JogadoresAdapter adapterPlacar = new JogadoresAdapter(JogadoresAdapter.Modo.PLACAR);
    private final JogadoresAdapter adapterRanking = new JogadoresAdapter(JogadoresAdapter.Modo.RANKING);

    private final Handler cronometro = new Handler(Looper.getMainLooper());
    private final Runnable tique = this::aoTicarCronometro;
    /** Lembra se o tempo já tinha acabado na última renderização, para redesenhar quando acabar. */
    private boolean tempoAcabouNaTela;

    public static Intent criarIntent(Context context, String codigo, Papel papel) {
        return new Intent(context, PartidaActivity.class)
                .putExtra(EXTRA_CODIGO, codigo)
                .putExtra(EXTRA_PAPEL, papel.name());
    }

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        binding = ActivityPartidaBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());

        String codigo = getIntent().getStringExtra(EXTRA_CODIGO);
        Papel papel = Papel.valueOf(getIntent().getStringExtra(EXTRA_PAPEL));
        viewModel = new ViewModelProvider(this, FabricaViewModel.de(PartidaViewModel.class,
                () -> new PartidaViewModel(codigo, papel, QuizApplication.container(this).getSalaRepository())))
                .get(PartidaViewModel.class);

        configurarListas();
        configurarBotoes();
        observarViewModel();
    }

    /** O polling e o cronômetro só rodam com a tela visível. */
    @Override
    protected void onStart() {
        super.onStart();
        viewModel.iniciarAtualizacao();
        cronometro.post(tique);
    }

    @Override
    protected void onStop() {
        super.onStop();
        viewModel.pararAtualizacao();
        cronometro.removeCallbacks(tique);
    }

    // ---------------------------------------------------------------- configuração

    private void configurarListas() {
        binding.lobby.listaJogadores.setLayoutManager(new LinearLayoutManager(this));
        binding.lobby.listaJogadores.setAdapter(adapterLobby);
        binding.resultado.placar.setLayoutManager(new LinearLayoutManager(this));
        binding.resultado.placar.setAdapter(adapterPlacar);
        binding.ranking.listaRanking.setLayoutManager(new LinearLayoutManager(this));
        binding.ranking.listaRanking.setAdapter(adapterRanking);
    }

    private void configurarBotoes() {
        binding.toolbar.setNavigationOnClickListener(v -> finish());
        binding.btnTentarNovamente.setOnClickListener(v -> {
            viewModel.pararAtualizacao();
            viewModel.iniciarAtualizacao();
        });
        binding.lobby.btnIniciar.setOnClickListener(v -> viewModel.iniciarPartida());
        binding.pergunta.btnEncerrarPergunta.setOnClickListener(v -> viewModel.encerrarPergunta());
        binding.ranking.btnSair.setOnClickListener(v -> finish());
    }

    private void observarViewModel() {
        viewModel.getEstado().observe(this, estado -> renderizar());
        viewModel.getAlternativaEnviadaId().observe(this, id -> renderizar());
        viewModel.getErroConexao().observe(this, erro -> renderizar());
        viewModel.getAcaoEmAndamento().observe(this, emAndamento -> renderizar());
        viewModel.getRankingFinal().observe(this, ranking -> renderizar());
        viewModel.getMensagem().observe(this, evento -> {
            String texto = evento.consumir();
            if (texto != null) {
                Snackbar.make(binding.getRoot(), texto, Snackbar.LENGTH_LONG).show();
            }
        });
    }

    // ---------------------------------------------------------------- renderização

    private void renderizar() {
        EstadoSala estado = viewModel.getEstado().getValue();
        String erroConexao = viewModel.getErroConexao().getValue();
        boolean temEstado = estado != null;

        binding.bannerConexao.setVisibility(temEstado && erroConexao != null ? View.VISIBLE : View.GONE);
        binding.carregando.setVisibility(!temEstado && erroConexao == null ? View.VISIBLE : View.GONE);
        binding.painelErro.setVisibility(!temEstado && erroConexao != null ? View.VISIBLE : View.GONE);
        binding.textoErro.setText(erroConexao);

        binding.toolbar.setTitle(temEstado ? estado.getTituloQuiz()
                : getString(R.string.partida_titulo_sala, viewModel.getCodigo()));

        StatusSala status = temEstado ? estado.getStatus() : null;
        binding.lobby.getRoot().setVisibility(status == StatusSala.AGUARDANDO_JOGADORES ? View.VISIBLE : View.GONE);
        binding.pergunta.getRoot().setVisibility(status == StatusSala.PERGUNTA_ATIVA ? View.VISIBLE : View.GONE);
        binding.resultado.getRoot().setVisibility(status == StatusSala.RESULTADO_PERGUNTA ? View.VISIBLE : View.GONE);
        binding.ranking.getRoot().setVisibility(status == StatusSala.FINALIZADA ? View.VISIBLE : View.GONE);
        if (status == null) {
            return;
        }
        switch (status) {
            case AGUARDANDO_JOGADORES:
                renderizarLobby(estado);
                break;
            case PERGUNTA_ATIVA:
                renderizarPergunta(estado);
                break;
            case RESULTADO_PERGUNTA:
                renderizarResultado(estado);
                break;
            case FINALIZADA:
                renderizarRanking(estado);
                break;
        }
    }

    private void renderizarLobby(EstadoSala estado) {
        ConteudoLobbyBinding lobby = binding.lobby;
        boolean anfitriao = viewModel.getPapel() == Papel.ANFITRIAO;
        boolean temJogadores = estado.getTotalJogadores() > 0;

        lobby.codigo.setText(estado.getCodigo());
        lobby.totalPerguntas.setText(getString(R.string.lobby_total_perguntas, estado.getTotalPerguntas()));
        lobby.instrucao.setText(anfitriao ? R.string.lobby_instrucao_anfitriao : R.string.lobby_instrucao_jogador);
        lobby.btnIniciar.setVisibility(anfitriao ? View.VISIBLE : View.GONE);
        lobby.btnIniciar.setText(temJogadores ? R.string.lobby_iniciar : R.string.lobby_aguardando_jogadores);
        lobby.btnIniciar.setEnabled(temJogadores && !acaoEmAndamento());
        lobby.aguardando.setVisibility(anfitriao ? View.GONE : View.VISIBLE);
        lobby.tituloJogadores.setText(getString(R.string.lobby_jogadores, estado.getTotalJogadores()));
        adapterLobby.submitList(estado.getJogadores());
    }

    private void renderizarPergunta(EstadoSala estado) {
        PerguntaPartida pergunta = estado.getPergunta();
        if (pergunta == null) {
            return;
        }
        ConteudoPerguntaBinding tela = binding.pergunta;
        boolean jogador = viewModel.getPapel() == Papel.JOGADOR;
        Long enviada = alternativaEnviada(estado);
        tempoAcabouNaTela = tempoRestanteMs(estado) == 0;
        boolean podeResponder = jogador && enviada == null && !tempoAcabouNaTela;

        tela.numero.setText(getString(R.string.pergunta_numero, estado.getNumeroPerguntaAtual(), estado.getTotalPerguntas()));
        tela.enunciado.setText(pergunta.getEnunciado());
        tela.respostasRecebidas.setText(getString(R.string.pergunta_respostas,
                (int) estado.getRespostasRecebidas(), estado.getTotalJogadores()));
        atualizarCronometro(estado);

        CartoesDeAlternativas.preencher(tela.gradeAlternativas, pergunta.getAlternativas(), (indice, alternativa, cartao) -> {
            if (enviada != null) {
                boolean escolhida = alternativa.getId() == enviada;
                destacar(cartao.getRoot(), escolhida);
                cartao.getRoot().setAlpha(escolhida ? 1f : TRANSPARENCIA_APAGADA);
            }
            if (podeResponder) {
                cartao.getRoot().setOnClickListener(v -> viewModel.responder(alternativa.getId()));
            } else {
                cartao.getRoot().setClickable(false);
            }
        });

        tela.btnEncerrarPergunta.setVisibility(jogador ? View.GONE : View.VISIBLE);
        tela.btnEncerrarPergunta.setEnabled(!acaoEmAndamento());
        if (jogador && enviada != null) {
            tela.aviso.setText(R.string.pergunta_resposta_enviada);
        } else if (jogador && tempoAcabouNaTela) {
            tela.aviso.setText(R.string.pergunta_tempo_esgotado);
        } else {
            tela.aviso.setText(null);
        }
    }

    private void renderizarResultado(EstadoSala estado) {
        PerguntaPartida pergunta = estado.getPergunta();
        if (pergunta == null) {
            return;
        }
        ConteudoResultadoBinding tela = binding.resultado;
        boolean jogador = viewModel.getPapel() == Papel.JOGADOR;

        tela.cardFeedback.setVisibility(jogador ? View.VISIBLE : View.GONE);
        if (jogador) {
            preencherFeedback(tela, estado);
        }
        tela.enunciado.setText(pergunta.getEnunciado());
        Long corretaId = pergunta.getAlternativaCorretaId();
        CartoesDeAlternativas.preencher(tela.gradeAlternativas, pergunta.getAlternativas(), (indice, alternativa, cartao) -> {
            boolean correta = corretaId != null && alternativa.getId() == corretaId;
            long votos = alternativa.getTotalRespostas() == null ? 0 : alternativa.getTotalRespostas();
            cartao.rodape.setVisibility(View.VISIBLE);
            cartao.rodape.setText(getString(R.string.resultado_votos, (int) votos));
            cartao.iconeCorreta.setVisibility(correta ? View.VISIBLE : View.GONE);
            cartao.getRoot().setAlpha(correta ? 1f : TRANSPARENCIA_APAGADA);
            destacar(cartao.getRoot(), correta);
        });

        List<JogadorResumo> jogadores = estado.getJogadores();
        adapterPlacar.submitList(jogadores.subList(0, Math.min(TAMANHO_PLACAR, jogadores.size())));

        atualizarContagemDoIntervalo(estado);
    }

    private void preencherFeedback(ConteudoResultadoBinding tela, EstadoSala estado) {
        MinhaResposta resposta = estado.getMinhaResposta();
        int cor;
        if (resposta == null) {
            tela.feedbackTitulo.setText(R.string.resultado_sem_resposta);
            cor = R.color.neutro;
        } else if (Boolean.TRUE.equals(resposta.getCorreta())) {
            int pontos = resposta.getPontos() == null ? 0 : resposta.getPontos();
            tela.feedbackTitulo.setText(getString(R.string.resultado_acertou, pontos));
            cor = R.color.acerto;
        } else {
            tela.feedbackTitulo.setText(R.string.resultado_errou);
            cor = R.color.erro;
        }
        tela.cardFeedback.setCardBackgroundColor(ContextCompat.getColor(this, cor));

        JogadorResumo eu = estado.getJogadorAtual();
        tela.feedbackPosicao.setVisibility(eu == null ? View.GONE : View.VISIBLE);
        if (eu != null) {
            tela.feedbackPosicao.setText(getString(R.string.resultado_posicao, eu.getPosicao(), eu.getPontuacao()));
        }
    }

    private void renderizarRanking(EstadoSala estado) {
        ConteudoRankingBinding tela = binding.ranking;
        List<JogadorResumo> ranking = viewModel.getRankingFinal().getValue();
        if (ranking == null || ranking.isEmpty()) {
            ranking = estado.getJogadores();
        }
        JogadorResumo eu = estado.getJogadorAtual();
        tela.minhaColocacao.setVisibility(eu == null ? View.GONE : View.VISIBLE);
        if (eu != null) {
            tela.minhaColocacao.setText(getString(R.string.ranking_minha_posicao, eu.getPosicao(), eu.getPontuacao()));
            adapterRanking.setApelidoDestacado(eu.getApelido());
        }
        adapterRanking.submitList(ranking);
    }

    // ---------------------------------------------------------------- cronômetro

    private void aoTicarCronometro() {
        EstadoSala estado = viewModel.getEstado().getValue();
        if (estado != null && estado.getStatus() == StatusSala.PERGUNTA_ATIVA) {
            atualizarCronometro(estado);
            // Quando o tempo acaba na tela, redesenha para desabilitar as alternativas.
            if (!tempoAcabouNaTela && tempoRestanteMs(estado) == 0) {
                renderizar();
            }
        } else if (estado != null && estado.getStatus() == StatusSala.RESULTADO_PERGUNTA) {
            atualizarContagemDoIntervalo(estado);
        }
        cronometro.postDelayed(tique, INTERVALO_CRONOMETRO_MS);
    }

    /** Contagem do intervalo de resultado, igual para todos: a próxima etapa abre sozinha. */
    private void atualizarContagemDoIntervalo(EstadoSala estado) {
        long segundos = TempoUtils.segundosParaExibir(tempoRestanteMs(estado));
        binding.resultado.contagemProximaEtapa.setText(getString(estado.isPossuiProximaPergunta()
                ? R.string.resultado_proxima_em : R.string.resultado_final_em, segundos));
    }

    private void atualizarCronometro(EstadoSala estado) {
        PerguntaPartida pergunta = estado.getPergunta();
        if (pergunta == null) {
            return;
        }
        long restante = tempoRestanteMs(estado);
        ConteudoPerguntaBinding tela = binding.pergunta;
        tela.segundos.setText(getString(R.string.pergunta_segundos, TempoUtils.segundosParaExibir(restante)));
        tela.segundos.setTextColor(ContextCompat.getColor(this,
                restante < AVISO_TEMPO_ACABANDO_MS ? R.color.erro : R.color.alternativa_b));
        int progresso = Math.round(TempoUtils.fracaoRestante(restante, pergunta.getTempoLimiteSegundos()) * 1000);
        tela.barraTempo.setProgressCompat(progresso, false);
    }

    private long tempoRestanteMs(EstadoSala estado) {
        return TempoUtils.restanteMs(estado.getTempoRestanteMs(), viewModel.getRecebidoEmMs(),
                SystemClock.elapsedRealtime());
    }

    // ---------------------------------------------------------------- auxiliares

    private Long alternativaEnviada(EstadoSala estado) {
        Long enviada = viewModel.getAlternativaEnviadaId().getValue();
        if (enviada == null && estado.getMinhaResposta() != null) {
            enviada = estado.getMinhaResposta().getAlternativaId();
        }
        return enviada;
    }

    private boolean acaoEmAndamento() {
        return Boolean.TRUE.equals(viewModel.getAcaoEmAndamento().getValue());
    }

    private void destacar(com.google.android.material.card.MaterialCardView cartao, boolean destaque) {
        int espessura = destaque ? Math.round(ESPESSURA_DESTAQUE_DP * getResources().getDisplayMetrics().density) : 0;
        cartao.setStrokeWidth(espessura);
    }
}
