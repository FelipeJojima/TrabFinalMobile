package br.edu.quizmultiplayer.util;

import android.text.Editable;
import android.text.TextWatcher;

/** Versão enxuta do TextWatcher, para usar com lambda quando só importa o texto final. */
@FunctionalInterface
public interface AoAlterarTexto {

    void aoAlterar(String texto);

    static TextWatcher observar(AoAlterarTexto acao) {
        return new TextWatcher() {
            @Override
            public void beforeTextChanged(CharSequence s, int inicio, int quantidade, int depois) {
            }

            @Override
            public void onTextChanged(CharSequence s, int inicio, int antes, int quantidade) {
            }

            @Override
            public void afterTextChanged(Editable texto) {
                acao.aoAlterar(texto.toString());
            }
        };
    }
}
