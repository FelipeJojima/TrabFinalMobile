package br.edu.quizmultiplayer.api.security;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import br.edu.quizmultiplayer.api.domain.SegredoArmazenado;
import br.edu.quizmultiplayer.api.repository.SegredoRepository;
import java.time.Clock;
import java.time.Instant;
import java.util.Arrays;
import java.util.Base64;
import java.util.Optional;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;

class GerenciadorSegredoJwtTest {

    private final SegredoRepository repository = mock(SegredoRepository.class);
    private final CriptografiaAes criptografia = new CriptografiaAes("7RYyZ+PdnteB5zOlX5vPWlcBdtE/mj/3aM3SuuelpIU=");
    private final GerenciadorSegredoJwt gerenciador =
            new GerenciadorSegredoJwt(repository, criptografia, Clock.systemUTC());

    @Test
    void naPrimeiraVezGeraOSegredoEGravaCriptografado() {
        when(repository.findById(GerenciadorSegredoJwt.NOME)).thenReturn(Optional.empty());

        byte[] segredo = gerenciador.obterSegredo();

        ArgumentCaptor<SegredoArmazenado> gravado = ArgumentCaptor.forClass(SegredoArmazenado.class);
        verify(repository).saveAndFlush(gravado.capture());
        String valorNoBanco = gravado.getValue().getValorCriptografado();

        assertThat(segredo).hasSize(GerenciadorSegredoJwt.TAMANHO_SEGREDO_BYTES);
        assertThat(valorNoBanco).doesNotContain(Base64.getEncoder().encodeToString(segredo));
        assertThat(criptografia.descriptografar(valorNoBanco)).isEqualTo(segredo);
    }

    @Test
    void depoisReutilizaOSegredoJaGravado() {
        byte[] existente = new byte[GerenciadorSegredoJwt.TAMANHO_SEGREDO_BYTES];
        Arrays.fill(existente, (byte) 7);
        when(repository.findById(GerenciadorSegredoJwt.NOME)).thenReturn(Optional.of(
                new SegredoArmazenado(GerenciadorSegredoJwt.NOME, criptografia.criptografar(existente), Instant.now())));

        assertThat(gerenciador.obterSegredo()).isEqualTo(existente);
        verify(repository, never()).saveAndFlush(any());
    }

    @Test
    void chaveMestraTrocadaImpedeLerOSegredo() {
        CriptografiaAes outraChave = new CriptografiaAes("A6mLyCrH1biZgithYxg3WV9zlGPaGqqQ5ziZwOTImwg=");
        when(repository.findById(GerenciadorSegredoJwt.NOME)).thenReturn(Optional.of(new SegredoArmazenado(
                GerenciadorSegredoJwt.NOME, outraChave.criptografar(new byte[32]), Instant.now())));

        assertThatThrownBy(gerenciador::obterSegredo).isInstanceOf(IllegalStateException.class);
    }
}
