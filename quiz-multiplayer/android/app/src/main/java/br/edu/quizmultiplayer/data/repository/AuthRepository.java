package br.edu.quizmultiplayer.data.repository;

import br.edu.quizmultiplayer.data.ExecutorApi;
import br.edu.quizmultiplayer.data.RetornoApi;
import br.edu.quizmultiplayer.data.SessaoStorage;
import br.edu.quizmultiplayer.data.remote.QuizApi;
import br.edu.quizmultiplayer.data.remote.modelo.LoginRequest;
import br.edu.quizmultiplayer.data.remote.modelo.RegistroRequest;
import br.edu.quizmultiplayer.data.remote.modelo.TokenResponse;

/** Login e cadastro do anfitrião; guarda o JWT na sessão quando dá certo. */
public class AuthRepository {

    private final QuizApi api;
    private final ExecutorApi executor;
    private final SessaoStorage sessao;

    public AuthRepository(QuizApi api, ExecutorApi executor, SessaoStorage sessao) {
        this.api = api;
        this.executor = executor;
        this.sessao = sessao;
    }

    public void entrar(String email, String senha, RetornoApi<TokenResponse> retorno) {
        executor.executar(api.login(new LoginRequest(email.trim(), senha)), guardandoSessao(retorno));
    }

    public void cadastrar(String nome, String email, String senha, RetornoApi<TokenResponse> retorno) {
        executor.executar(api.registrar(new RegistroRequest(nome.trim(), email.trim(), senha)), guardandoSessao(retorno));
    }

    public void sair() {
        sessao.encerrarSessaoAnfitriao();
    }

    private RetornoApi<TokenResponse> guardandoSessao(RetornoApi<TokenResponse> retorno) {
        return resultado -> {
            if (resultado.isSucesso()) {
                sessao.salvarAnfitriao(resultado.getDados().getToken(), resultado.getDados().getNome());
            }
            retorno.aoConcluir(resultado);
        };
    }
}
