package br.edu.quizmultiplayer.api.security;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import br.edu.quizmultiplayer.api.domain.Usuario;
import br.edu.quizmultiplayer.api.support.RelogioAjustavel;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.time.Instant;
import org.junit.jupiter.api.Test;
import org.springframework.test.util.ReflectionTestUtils;

class JwtServiceTest {

    private static final byte[] SEGREDO = "segredo-de-teste-com-mais-de-32-bytes".getBytes(StandardCharsets.UTF_8);

    private final RelogioAjustavel relogio = new RelogioAjustavel(Instant.parse("2026-01-01T12:00:00Z"));
    private final JwtService service = new JwtService(SEGREDO, 12, relogio);

    @Test
    void tokenValidoDevolveOIdDoUsuario() {
        String token = service.gerarToken(usuarioComId(42L));
        assertThat(service.extrairUsuarioId(token)).contains(42L);
    }

    @Test
    void tokenExpiradoEhRecusado() {
        String token = service.gerarToken(usuarioComId(42L));
        relogio.avancar(Duration.ofHours(13));
        assertThat(service.extrairUsuarioId(token)).isEmpty();
    }

    @Test
    void tokenAdulteradoEhRecusado() {
        String token = service.gerarToken(usuarioComId(42L));
        assertThat(service.extrairUsuarioId(token + "x")).isEmpty();
        assertThat(service.extrairUsuarioId("qualquer-coisa")).isEmpty();
    }

    @Test
    void segredoAusenteOuCurtoEhRecusado() {
        assertThatThrownBy(() -> new JwtService(new byte[0], 12, relogio)).isInstanceOf(IllegalStateException.class);
        assertThatThrownBy(() -> new JwtService(new byte[16], 12, relogio)).isInstanceOf(IllegalStateException.class);
    }

    private static Usuario usuarioComId(Long id) {
        Usuario usuario = new Usuario("Ana", "ana@teste.com", "hash");
        ReflectionTestUtils.setField(usuario, "id", id);
        return usuario;
    }
}
