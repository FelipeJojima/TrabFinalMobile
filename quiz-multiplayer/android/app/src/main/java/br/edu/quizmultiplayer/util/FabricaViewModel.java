package br.edu.quizmultiplayer.util;

import androidx.annotation.NonNull;
import androidx.lifecycle.ViewModel;
import androidx.lifecycle.ViewModelProvider;
import java.util.function.Supplier;

/** Cria ViewModels que recebem dependências pelo construtor. */
public final class FabricaViewModel {

    private FabricaViewModel() {
    }

    public static <T extends ViewModel> ViewModelProvider.Factory de(Class<T> classe, Supplier<T> criador) {
        return new ViewModelProvider.Factory() {
            @NonNull
            @Override
            public <V extends ViewModel> V create(@NonNull Class<V> classePedida) {
                if (!classePedida.isAssignableFrom(classe)) {
                    throw new IllegalArgumentException("Fábrica não cria " + classePedida.getName());
                }
                return classePedida.cast(criador.get());
            }
        };
    }
}
