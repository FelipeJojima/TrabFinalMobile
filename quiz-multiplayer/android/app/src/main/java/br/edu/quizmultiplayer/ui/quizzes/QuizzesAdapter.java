package br.edu.quizmultiplayer.ui.quizzes;

import android.annotation.SuppressLint;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import androidx.annotation.NonNull;
import androidx.recyclerview.widget.DiffUtil;
import androidx.recyclerview.widget.ListAdapter;
import androidx.recyclerview.widget.RecyclerView;
import br.edu.quizmultiplayer.R;
import br.edu.quizmultiplayer.data.remote.modelo.QuizResumo;
import br.edu.quizmultiplayer.databinding.ItemQuizBinding;
import java.util.Objects;

public class QuizzesAdapter extends ListAdapter<QuizResumo, QuizzesAdapter.QuizViewHolder> {

    /** Ações disponíveis em cada cartão de quiz. */
    public interface Acoes {
        void abrirSala(QuizResumo quiz);
        void editar(QuizResumo quiz);
        void excluir(QuizResumo quiz);
    }

    private static final DiffUtil.ItemCallback<QuizResumo> COMPARADOR = new DiffUtil.ItemCallback<QuizResumo>() {
        @Override
        public boolean areItemsTheSame(@NonNull QuizResumo antigo, @NonNull QuizResumo novo) {
            return antigo.getId() == novo.getId();
        }

        @Override
        public boolean areContentsTheSame(@NonNull QuizResumo antigo, @NonNull QuizResumo novo) {
            return Objects.equals(antigo.getTitulo(), novo.getTitulo())
                    && Objects.equals(antigo.getDescricao(), novo.getDescricao())
                    && antigo.getTotalPerguntas() == novo.getTotalPerguntas();
        }
    };

    private final Acoes acoes;
    private boolean habilitado = true;

    public QuizzesAdapter(Acoes acoes) {
        super(COMPARADOR);
        this.acoes = acoes;
    }

    /** Desabilita os botões enquanto uma ação estiver em andamento. */
    @SuppressLint("NotifyDataSetChanged")
    public void setHabilitado(boolean habilitado) {
        if (this.habilitado != habilitado) {
            this.habilitado = habilitado;
            notifyDataSetChanged();
        }
    }

    @NonNull
    @Override
    public QuizViewHolder onCreateViewHolder(@NonNull ViewGroup pai, int tipo) {
        return new QuizViewHolder(ItemQuizBinding.inflate(LayoutInflater.from(pai.getContext()), pai, false));
    }

    @Override
    public void onBindViewHolder(@NonNull QuizViewHolder holder, int posicao) {
        holder.vincular(getItem(posicao));
    }

    class QuizViewHolder extends RecyclerView.ViewHolder {

        private final ItemQuizBinding binding;

        QuizViewHolder(ItemQuizBinding binding) {
            super(binding.getRoot());
            this.binding = binding;
        }

        void vincular(QuizResumo quiz) {
            binding.titulo.setText(quiz.getTitulo());
            binding.descricao.setText(quiz.getDescricao());
            binding.descricao.setVisibility(quiz.getDescricao() == null ? View.GONE : View.VISIBLE);
            binding.totalPerguntas.setText(itemView.getContext()
                    .getString(R.string.quizzes_total_perguntas, (int) quiz.getTotalPerguntas()));

            binding.btnAbrirSala.setOnClickListener(v -> acoes.abrirSala(quiz));
            binding.btnEditar.setOnClickListener(v -> acoes.editar(quiz));
            binding.btnExcluir.setOnClickListener(v -> acoes.excluir(quiz));

            binding.btnAbrirSala.setEnabled(habilitado);
            binding.btnEditar.setEnabled(habilitado);
            binding.btnExcluir.setEnabled(habilitado);
        }
    }
}
