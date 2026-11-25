package br.edu.quizmultiplayer.ui.partida;

import android.view.LayoutInflater;
import android.widget.LinearLayout;
import androidx.core.content.ContextCompat;
import br.edu.quizmultiplayer.data.remote.modelo.AlternativaPartida;
import br.edu.quizmultiplayer.databinding.ItemAlternativaBinding;
import java.util.List;

/** Monta a grade 2x2 de alternativas (também funciona com 2 ou 3). */
final class CartoesDeAlternativas {

    /** Ajusta cada cartão depois de criado: destaque, rodapé, clique. */
    interface Configurador {
        void configurar(int indice, AlternativaPartida alternativa, ItemAlternativaBinding cartao);
    }

    private static final int MARGEM_DP = 6;

    private CartoesDeAlternativas() {
    }

    static void preencher(LinearLayout grade, List<AlternativaPartida> alternativas, Configurador configurador) {
        grade.removeAllViews();
        LayoutInflater inflater = LayoutInflater.from(grade.getContext());
        int margem = Math.round(MARGEM_DP * grade.getResources().getDisplayMetrics().density);

        LinearLayout linha = null;
        for (int i = 0; i < alternativas.size(); i++) {
            if (i % 2 == 0) {
                linha = new LinearLayout(grade.getContext());
                linha.setOrientation(LinearLayout.HORIZONTAL);
                grade.addView(linha, new LinearLayout.LayoutParams(
                        LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT));
            }
            ItemAlternativaBinding cartao = ItemAlternativaBinding.inflate(inflater, linha, false);
            cartao.getRoot().setCardBackgroundColor(ContextCompat.getColor(grade.getContext(), CoresAlternativas.cor(i)));
            cartao.letra.setText(CoresAlternativas.letra(i));
            cartao.texto.setText(alternativas.get(i).getTexto());
            configurador.configurar(i, alternativas.get(i), cartao);

            LinearLayout.LayoutParams parametros = new LinearLayout.LayoutParams(0,
                    LinearLayout.LayoutParams.WRAP_CONTENT, 1f);
            parametros.setMargins(margem, margem, margem, margem);
            linha.addView(cartao.getRoot(), parametros);
        }
        // Com número ímpar de alternativas, um espaço vazio mantém as colunas alinhadas.
        if (linha != null && alternativas.size() % 2 == 1) {
            linha.addView(new android.view.View(grade.getContext()),
                    new LinearLayout.LayoutParams(0, 0, 1f));
        }
    }
}
