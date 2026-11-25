package br.edu.quizmultiplayer.data;

import android.content.Context;
import android.content.SharedPreferences;

/** Guarda o JWT do anfitrião e o token do jogador da sala atual. */
public class SessaoStorage {

    private static final String CHAVE_TOKEN = "token_anfitriao";
    private static final String CHAVE_NOME = "nome_anfitriao";
    private static final String CHAVE_JOGADOR_SALA = "jogador_sala";
    private static final String CHAVE_JOGADOR_TOKEN = "jogador_token";
    private static final String CHAVE_JOGADOR_APELIDO = "jogador_apelido";

    private final SharedPreferences prefs;

    public SessaoStorage(Context context) {
        this.prefs = context.getSharedPreferences("sessao", Context.MODE_PRIVATE);
    }

    public String getTokenAnfitriao() {
        return prefs.getString(CHAVE_TOKEN, null);
    }

    public boolean isAnfitriaoLogado() {
        return getTokenAnfitriao() != null;
    }

    public void salvarAnfitriao(String token, String nome) {
        prefs.edit().putString(CHAVE_TOKEN, token).putString(CHAVE_NOME, nome).apply();
    }

    public void encerrarSessaoAnfitriao() {
        prefs.edit().remove(CHAVE_TOKEN).remove(CHAVE_NOME).apply();
    }

    public void salvarJogador(String codigoSala, String token, String apelido) {
        prefs.edit()
                .putString(CHAVE_JOGADOR_SALA, codigoSala)
                .putString(CHAVE_JOGADOR_TOKEN, token)
                .putString(CHAVE_JOGADOR_APELIDO, apelido)
                .apply();
    }

    public String getTokenJogador(String codigoSala) {
        boolean mesmaSala = codigoSala.equals(prefs.getString(CHAVE_JOGADOR_SALA, null));
        return mesmaSala ? prefs.getString(CHAVE_JOGADOR_TOKEN, null) : null;
    }
}
