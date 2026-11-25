package br.edu.quizmultiplayer.api.security;

import br.edu.quizmultiplayer.api.domain.Usuario;
import io.jsonwebtoken.Claims;
import io.jsonwebtoken.JwtException;
import io.jsonwebtoken.JwtParser;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.Date;
import java.util.Optional;
import javax.crypto.SecretKey;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

/**
 * Emissão e validação de tokens JWT dos anfitriões. O segredo que assina os tokens vem do
 * {@link GerenciadorSegredoJwt}, que o guarda criptografado no banco.
 */
@Service
public class JwtService {

    /** HMAC-SHA256 exige uma chave de pelo menos 256 bits. */
    static final int TAMANHO_MINIMO_SEGREDO = 32;

    private final SecretKey chave;
    private final JwtParser parser;
    private final Duration validade;
    private final Clock clock;

    @Autowired
    public JwtService(GerenciadorSegredoJwt gerenciadorSegredo,
                      @Value("${app.jwt.validade-horas}") long validadeHoras,
                      Clock clock) {
        this(gerenciadorSegredo.obterSegredo(), validadeHoras, clock);
    }

    /** Usado diretamente pelos testes, com um segredo conhecido. */
    JwtService(byte[] segredo, long validadeHoras, Clock clock) {
        if (segredo == null || segredo.length < TAMANHO_MINIMO_SEGREDO) {
            throw new IllegalStateException("O segredo do JWT deve ter pelo menos " + TAMANHO_MINIMO_SEGREDO + " bytes.");
        }
        this.chave = Keys.hmacShaKeyFor(segredo);
        this.validade = Duration.ofHours(validadeHoras);
        this.clock = clock;
        // A expiração é conferida com o mesmo relógio usado na emissão.
        this.parser = Jwts.parser()
                .verifyWith(chave)
                .clock(() -> Date.from(clock.instant()))
                .build();
    }

    public String gerarToken(Usuario usuario) {
        Instant agora = clock.instant();
        return Jwts.builder()
                .subject(String.valueOf(usuario.getId()))
                .claim("nome", usuario.getNome())
                .issuedAt(Date.from(agora))
                .expiration(Date.from(agora.plus(validade)))
                .signWith(chave)
                .compact();
    }

    public Optional<Long> extrairUsuarioId(String token) {
        try {
            Claims claims = parser.parseSignedClaims(token).getPayload();
            return Optional.of(Long.valueOf(claims.getSubject()));
        } catch (JwtException | IllegalArgumentException e) {
            return Optional.empty();
        }
    }
}
