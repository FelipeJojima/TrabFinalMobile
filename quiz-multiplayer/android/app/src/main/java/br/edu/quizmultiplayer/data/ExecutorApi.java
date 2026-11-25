package br.edu.quizmultiplayer.data;

import android.util.Log;
import androidx.annotation.NonNull;
import br.edu.quizmultiplayer.data.remote.modelo.ErroResponse;
import com.google.gson.Gson;
import com.google.gson.JsonParseException;
import java.io.IOException;
import java.util.Map;
import okhttp3.ResponseBody;
import retrofit2.Call;
import retrofit2.Callback;
import retrofit2.Response;

/**
 * Executa chamadas do Retrofit em segundo plano e traduz falhas HTTP e de rede em
 * mensagens amigáveis. O Retrofit entrega o retorno na thread principal.
 */
public class ExecutorApi {

    /** Filtre o Logcat por esta tag para ver o motivo técnico de cada falha de rede. */
    private static final String TAG = "QuizApi";

    private final Gson gson;

    public ExecutorApi(Gson gson) {
        this.gson = gson;
    }

    public <T> void executar(Call<T> chamada, RetornoApi<T> retorno) {
        chamada.enqueue(new Callback<T>() {
            @Override
            public void onResponse(@NonNull Call<T> call, @NonNull Response<T> response) {
                if (response.isSuccessful()) {
                    retorno.aoConcluir(Resultado.sucesso(response.body()));
                } else {
                    String mensagem = extrairMensagem(response);
                    Log.w(TAG, "HTTP " + response.code() + " em " + descrever(call) + ": " + mensagem);
                    retorno.aoConcluir(Resultado.erro(mensagem, response.code()));
                }
            }

            @Override
            public void onFailure(@NonNull Call<T> call, @NonNull Throwable erro) {
                if (!call.isCanceled()) {
                    Log.w(TAG, "Falha de rede em " + descrever(call), erro);
                    retorno.aoConcluir(Resultado.erro(mensagemDeFalha(erro)));
                }
            }
        });
    }

    private static String descrever(Call<?> chamada) {
        return chamada.request().method() + " " + chamada.request().url().encodedPath();
    }

    private String extrairMensagem(Response<?> response) {
        ErroResponse erro = null;
        try (ResponseBody corpo = response.errorBody()) {
            if (corpo != null) {
                erro = gson.fromJson(corpo.string(), ErroResponse.class);
            }
        } catch (IOException | JsonParseException ignorada) {
            // Corpo ausente ou fora do formato esperado: usa a mensagem genérica abaixo.
        }
        if (erro != null && !erro.getCampos().isEmpty()) {
            return juntarLinhas(erro.getCampos());
        }
        if (erro != null && erro.getMensagem() != null && !erro.getMensagem().trim().isEmpty()) {
            return erro.getMensagem();
        }
        return "Erro inesperado (HTTP " + response.code() + ").";
    }

    private static String juntarLinhas(Map<String, String> campos) {
        StringBuilder texto = new StringBuilder();
        for (String mensagem : campos.values()) {
            if (texto.length() > 0) {
                texto.append('\n');
            }
            texto.append(mensagem);
        }
        return texto.toString();
    }

    static String mensagemDeFalha(Throwable erro) {
        if (erro instanceof JsonParseException) {
            return "O servidor enviou uma resposta inesperada.";
        }
        if (erro instanceof IOException) {
            return "Não foi possível conectar ao servidor. Verifique a conexão e a URL da API.";
        }
        return "Erro inesperado ao falar com o servidor.";
    }
}
