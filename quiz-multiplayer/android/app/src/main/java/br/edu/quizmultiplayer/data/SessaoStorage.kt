package br.edu.quizmultiplayer.data

import android.content.Context

/** Guarda o JWT do anfitrião e o token do jogador da sala atual. */
class SessaoStorage(context: Context) {

    private val prefs = context.getSharedPreferences("sessao", Context.MODE_PRIVATE)

    val tokenAnfitriao: String?
        get() = prefs.getString(CHAVE_TOKEN, null)

    val nomeAnfitriao: String?
        get() = prefs.getString(CHAVE_NOME, null)

    val anfitriaoLogado: Boolean
        get() = tokenAnfitriao != null

    fun salvarAnfitriao(token: String, nome: String) {
        prefs.edit().putString(CHAVE_TOKEN, token).putString(CHAVE_NOME, nome).apply()
    }

    fun encerrarSessaoAnfitriao() {
        prefs.edit().remove(CHAVE_TOKEN).remove(CHAVE_NOME).apply()
    }

    fun salvarJogador(codigoSala: String, token: String, apelido: String) {
        prefs.edit()
            .putString(CHAVE_JOGADOR_SALA, codigoSala)
            .putString(CHAVE_JOGADOR_TOKEN, token)
            .putString(CHAVE_JOGADOR_APELIDO, apelido)
            .apply()
    }

    fun tokenJogador(codigoSala: String): String? =
        if (prefs.getString(CHAVE_JOGADOR_SALA, null) == codigoSala) prefs.getString(CHAVE_JOGADOR_TOKEN, null) else null

    private companion object {
        const val CHAVE_TOKEN = "token_anfitriao"
        const val CHAVE_NOME = "nome_anfitriao"
        const val CHAVE_JOGADOR_SALA = "jogador_sala"
        const val CHAVE_JOGADOR_TOKEN = "jogador_token"
        const val CHAVE_JOGADOR_APELIDO = "jogador_apelido"
    }
}
