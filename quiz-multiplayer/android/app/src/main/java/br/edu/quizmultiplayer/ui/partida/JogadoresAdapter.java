package br.edu.quizmultiplayer.ui.partida;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import androidx.annotation.NonNull;
import androidx.core.content.ContextCompat;
import androidx.recyclerview.widget.DiffUtil;
import androidx.recyclerview.widget.ListAdapter;
import androidx.recyclerview.widget.RecyclerView;
import br.edu.quizmultiplayer.R;
import br.edu.quizmultiplayer.data.remote.modelo.JogadorResumo;
import br.edu.quizmultiplayer.databinding.ItemJogadorBinding;
import com.google.android.material.color.MaterialColors;
import java.util.Objects;

/** Lista de jogadores usada no lobby (só nomes), no placar e no ranking final. */
public class JogadoresAdapter extends ListAdapter<JogadorResumo, JogadoresAdapter.JogadorViewHolder> {

    public enum Modo { NOMES, PLACAR, RANKING }

    private static final int[] CORES_PODIO = {R.color.ouro, R.color.prata, R.color.bronze};

    private static final DiffUtil.ItemCallback<JogadorResumo> COMPARADOR = new DiffUtil.ItemCallback<JogadorResumo>() {
        @Override
        public boolean areItemsTheSame(@NonNull JogadorResumo antigo, @NonNull JogadorResumo novo) {
            return Objects.equals(antigo.getApelido(), novo.getApelido());
        }

        @Override
        public boolean areContentsTheSame(@NonNull JogadorResumo antigo, @NonNull JogadorResumo novo) {
            return antigo.getPosicao() == novo.getPosicao() && antigo.getPontuacao() == novo.getPontuacao();
        }
    };

    private final Modo modo;
    private String apelidoDestacado;

    public JogadoresAdapter(Modo modo) {
        super(COMPARADOR);
        this.modo = modo;
    }

    /** Destaca o próprio jogador no ranking final. */
    public void setApelidoDestacado(String apelido) {
        this.apelidoDestacado = apelido;
    }

    @NonNull
    @Override
    public JogadorViewHolder onCreateViewHolder(@NonNull ViewGroup pai, int tipo) {
        return new JogadorViewHolder(ItemJogadorBinding.inflate(LayoutInflater.from(pai.getContext()), pai, false));
    }

    @Override
    public void onBindViewHolder(@NonNull JogadorViewHolder holder, int posicao) {
        holder.vincular(getItem(posicao));
    }

    class JogadorViewHolder extends RecyclerView.ViewHolder {

        private final ItemJogadorBinding binding;

        JogadorViewHolder(ItemJogadorBinding binding) {
            super(binding.getRoot());
            this.binding = binding;
        }

        void vincular(JogadorResumo jogador) {
            boolean mostrarPontos = modo != Modo.NOMES;
            binding.apelido.setText(jogador.getApelido());
            binding.posicao.setVisibility(mostrarPontos ? View.VISIBLE : View.GONE);
            binding.pontos.setVisibility(mostrarPontos ? View.VISIBLE : View.GONE);
            binding.posicao.setText(itemView.getContext().getString(R.string.ranking_posicao, jogador.getPosicao()));
            binding.pontos.setText(itemView.getContext().getString(R.string.ranking_pontos, jogador.getPontuacao()));

            boolean podio = modo == Modo.RANKING && jogador.getPosicao() >= 1 && jogador.getPosicao() <= CORES_PODIO.length;
            int corPosicao = podio
                    ? ContextCompat.getColor(itemView.getContext(), CORES_PODIO[jogador.getPosicao() - 1])
                    : MaterialColors.getColor(itemView, com.google.android.material.R.attr.colorOnSurface);
            binding.posicao.setTextColor(corPosicao);

            boolean souEu = modo == Modo.RANKING && Objects.equals(jogador.getApelido(), apelidoDestacado);
            if (souEu) {
                itemView.setBackgroundColor(MaterialColors.getColor(itemView,
                        com.google.android.material.R.attr.colorPrimaryContainer));
            } else {
                itemView.setBackground(null);
            }
        }
    }
}
