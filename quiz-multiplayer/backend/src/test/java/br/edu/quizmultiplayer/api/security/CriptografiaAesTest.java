package br.edu.quizmultiplayer.api.security;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.nio.charset.StandardCharsets;
import java.util.Base64;
import org.junit.jupiter.api.Test;

class CriptografiaAesTest {

    private static final String CHAVE = "7RYyZ+PdnteB5zOlX5vPWlcBdtE/mj/3aM3SuuelpIU=";
    private static final String OUTRA_CHAVE = "A6mLyCrH1biZgithYxg3WV9zlGPaGqqQ5ziZwOTImwg=";
    private static final byte[] CONTEUDO = "conteúdo secreto".getBytes(StandardCharsets.UTF_8);

    private final CriptografiaAes criptografia = new CriptografiaAes(CHAVE);

    @Test
    void descriptografarDevolveOConteudoOriginal() {
        String criptografado = criptografia.criptografar(CONTEUDO);
        assertThat(criptografia.descriptografar(criptografado)).isEqualTo(CONTEUDO);
    }

    @Test
    void oValorCriptografadoNaoRevelaOConteudo() {
        String criptografado = criptografia.criptografar(CONTEUDO);
        assertThat(criptografado).doesNotContain(Base64.getEncoder().encodeToString(CONTEUDO));
        assertThat(new String(Base64.getDecoder().decode(criptografado), StandardCharsets.ISO_8859_1))
                .doesNotContain("secreto");
    }

    @Test
    void cadaCriptografiaUsaUmIvNovo() {
        assertThat(criptografia.criptografar(CONTEUDO)).isNotEqualTo(criptografia.criptografar(CONTEUDO));
    }

    @Test
    void valorAlteradoEhRecusado() {
        byte[] bytes = Base64.getDecoder().decode(criptografia.criptografar(CONTEUDO));
        bytes[bytes.length - 1] ^= 1;
        String adulterado = Base64.getEncoder().encodeToString(bytes);

        assertThatThrownBy(() -> criptografia.descriptografar(adulterado)).isInstanceOf(IllegalStateException.class);
    }

    @Test
    void outraChaveMestraNaoConsegueDescriptografar() {
        String criptografado = criptografia.criptografar(CONTEUDO);
        CriptografiaAes outra = new CriptografiaAes(OUTRA_CHAVE);

        assertThatThrownBy(() -> outra.descriptografar(criptografado)).isInstanceOf(IllegalStateException.class);
    }

    @Test
    void chaveMestraAusenteOuDoTamanhoErradoImpedeAInicializacao() {
        assertThatThrownBy(() -> new CriptografiaAes("")).isInstanceOf(IllegalStateException.class);
        assertThatThrownBy(() -> new CriptografiaAes("isto não é base64!")).isInstanceOf(IllegalStateException.class);
        assertThatThrownBy(() -> new CriptografiaAes(Base64.getEncoder().encodeToString(new byte[16])))
                .isInstanceOf(IllegalStateException.class);
    }
}
