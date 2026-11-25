package br.edu.quizmultiplayer.ui.partida;

import androidx.annotation.ColorRes;
import br.edu.quizmultiplayer.R;

/** Cada alternativa tem cor e letra próprias, facilitando a leitura rápida durante o jogo. */
public final class CoresAlternativas {

    private static final int[] CORES = {
            R.color.alternativa_a, R.color.alternativa_b, R.color.alternativa_c, R.color.alternativa_d};
    private static final String[] LETRAS = {"A", "B", "C", "D"};

    private CoresAlternativas() {
    }

    @ColorRes
    public static int cor(int indice) {
        return CORES[indice % CORES.length];
    }

    public static String letra(int indice) {
        return LETRAS[indice % LETRAS.length];
    }
}
