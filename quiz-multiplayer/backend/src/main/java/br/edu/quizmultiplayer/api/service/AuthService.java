package br.edu.quizmultiplayer.api.service;

import br.edu.quizmultiplayer.api.domain.Usuario;
import br.edu.quizmultiplayer.api.dto.auth.LoginRequest;
import br.edu.quizmultiplayer.api.dto.auth.RegistroRequest;
import br.edu.quizmultiplayer.api.dto.auth.TokenResponse;
import br.edu.quizmultiplayer.api.exception.ConflitoException;
import br.edu.quizmultiplayer.api.exception.CredenciaisInvalidasException;
import br.edu.quizmultiplayer.api.repository.UsuarioRepository;
import br.edu.quizmultiplayer.api.security.JwtService;
import java.util.Locale;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class AuthService {

    private final UsuarioRepository usuarioRepository;
    private final PasswordEncoder passwordEncoder;
    private final JwtService jwtService;

    public AuthService(UsuarioRepository usuarioRepository, PasswordEncoder passwordEncoder, JwtService jwtService) {
        this.usuarioRepository = usuarioRepository;
        this.passwordEncoder = passwordEncoder;
        this.jwtService = jwtService;
    }

    @Transactional
    public TokenResponse registrar(RegistroRequest request) {
        String email = normalizarEmail(request.email());
        if (usuarioRepository.existsByEmailIgnoreCase(email)) {
            throw new ConflitoException("Já existe uma conta com este e-mail.");
        }
        Usuario usuario = usuarioRepository.save(
                new Usuario(request.nome().trim(), email, passwordEncoder.encode(request.senha())));
        return gerarToken(usuario);
    }

    @Transactional(readOnly = true)
    public TokenResponse login(LoginRequest request) {
        Usuario usuario = usuarioRepository.findByEmailIgnoreCase(normalizarEmail(request.email()))
                .filter(u -> passwordEncoder.matches(request.senha(), u.getSenhaHash()))
                .orElseThrow(CredenciaisInvalidasException::new);
        return gerarToken(usuario);
    }

    private TokenResponse gerarToken(Usuario usuario) {
        return new TokenResponse(jwtService.gerarToken(usuario), usuario.getId(), usuario.getNome());
    }

    private static String normalizarEmail(String email) {
        return email.trim().toLowerCase(Locale.ROOT);
    }
}
