package br.edu.quizmultiplayer.data.repository;

import br.edu.quizmultiplayer.data.ExecutorApi;
import br.edu.quizmultiplayer.data.Resultado;
import br.edu.quizmultiplayer.data.RetornoApi;
import br.edu.quizmultiplayer.data.SessaoStorage;
import br.edu.quizmultiplayer.data.remote.QuizApi;
import br.edu.quizmultiplayer.data.remote.modelo.CriarSalaRequest;
import br.edu.quizmultiplayer.data.remote.modelo.EntrarSalaRequest;
import br.edu.quizmultiplayer.data.remote.modelo.EntrarSalaResponse;
import br.edu.quizmultiplayer.data.remote.modelo.EstadoSala;
import br.edu.quizmultiplayer.data.remote.modelo.JogadorResumo;
import br.edu.quizmultiplayer.data.remote.modelo.ResponderRequest;
import br.edu.quizmultiplayer.data.remote.modelo.RespostaRegistrada;
import br.edu.quizmultiplayer.data.remote.modelo.SalaCriada;
import java.util.List;
import java.util.Locale;

/** Salas e partida. Guarda o token do jogador ao entrar e o envia nas chamadas seguintes. */
public class SalaRepository {

    private final QuizApi api;
    private final ExecutorApi executor;
    private final SessaoStorage sessao;

    public SalaRepository(QuizApi api, ExecutorApi executor, SessaoStorage sessao) {
        this.api = api;
        this.executor = executor;
        this.sessao = sessao;
    }

    public void criar(long quizId, RetornoApi<SalaCriada> retorno) {
        executor.executar(api.criarSala(new CriarSalaRequest(quizId)), retorno);
    }

    public void entrar(String codigo, String apelido, RetornoApi<EntrarSalaResponse> retorno) {
        String codigoNormalizado = codigo.trim().toUpperCase(Locale.ROOT);
        executor.executar(api.entrarSala(codigoNormalizado, new EntrarSalaRequest(apelido.trim())), resultado -> {
            if (resultado.isSucesso()) {
                EntrarSalaResponse dados = resultado.getDados();
                sessao.salvarJogador(dados.getCodigo(), dados.getToken(), dados.getApelido());
            }
            retorno.aoConcluir(resultado);
        });
    }

    public void obterEstado(String codigo, boolean comoJogador, RetornoApi<EstadoSala> retorno) {
        String token = comoJogador ? sessao.getTokenJogador(codigo) : null;
        executor.executar(api.obterEstado(codigo, token), retorno);
    }

    public void iniciar(String codigo, RetornoApi<EstadoSala> retorno) {
        executor.executar(api.iniciarPartida(codigo), retorno);
    }

    public void encerrarPergunta(String codigo, RetornoApi<EstadoSala> retorno) {
        executor.executar(api.encerrarPergunta(codigo), retorno);
    }

    public void responder(String codigo, long alternativaId, RetornoApi<RespostaRegistrada> retorno) {
        String token = sessao.getTokenJogador(codigo);
        if (token == null) {
            retorno.aoConcluir(Resultado.erro("Sessão de jogador não encontrada."));
            return;
        }
        executor.executar(api.responder(codigo, token, new ResponderRequest(alternativaId)), retorno);
    }

    public void ranking(String codigo, RetornoApi<List<JogadorResumo>> retorno) {
        executor.executar(api.ranking(codigo), retorno);
    }
}
