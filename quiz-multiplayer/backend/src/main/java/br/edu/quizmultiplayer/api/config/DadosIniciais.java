package br.edu.quizmultiplayer.api.config;

import br.edu.quizmultiplayer.api.domain.Alternativa;
import br.edu.quizmultiplayer.api.domain.Pergunta;
import br.edu.quizmultiplayer.api.domain.Quiz;
import br.edu.quizmultiplayer.api.domain.Usuario;
import br.edu.quizmultiplayer.api.repository.QuizRepository;
import br.edu.quizmultiplayer.api.repository.UsuarioRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.CommandLineRunner;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

/**
 * Cria um usuário e um quiz de demonstração para facilitar a avaliação.
 * Só é ativado com app.seed.enabled=true (perfil dev), pois a senha é pública.
 */
@Component
@ConditionalOnProperty(name = "app.seed.enabled", havingValue = "true")
public class DadosIniciais implements CommandLineRunner {

    public static final String EMAIL_DEMO = "demo@quiz.com";
    public static final String SENHA_DEMO = "123456";
    private static final Logger log = LoggerFactory.getLogger(DadosIniciais.class);

    private final UsuarioRepository usuarioRepository;
    private final QuizRepository quizRepository;
    private final PasswordEncoder passwordEncoder;

    public DadosIniciais(UsuarioRepository usuarioRepository, QuizRepository quizRepository,
                         PasswordEncoder passwordEncoder) {
        this.usuarioRepository = usuarioRepository;
        this.quizRepository = quizRepository;
        this.passwordEncoder = passwordEncoder;
    }

    @Override
    @Transactional
    public void run(String... args) {
        if (usuarioRepository.existsByEmailIgnoreCase(EMAIL_DEMO)) {
            return;
        }
        Usuario demo = usuarioRepository.save(
                new Usuario("Professor Demo", EMAIL_DEMO, passwordEncoder.encode(SENHA_DEMO)));

        Quiz quiz = new Quiz("Conhecimentos Gerais", "Quiz de exemplo criado automaticamente.", demo);
        quiz.adicionarPergunta(pergunta("Qual é a capital da Austrália?", 1,
                "Sydney", "Camberra", "Melbourne", "Perth"));
        quiz.adicionarPergunta(pergunta("Quantos bits existem em um byte?", 1,
                "4", "8", "16", "32"));
        quiz.adicionarPergunta(pergunta("Qual linguagem o Google recomenda para novos apps Android?", 0,
                "Kotlin", "Swift", "C#", "Ruby"));
        quiz.adicionarPergunta(pergunta("Em uma API REST, qual método HTTP costuma criar um recurso?", 2,
                "GET", "DELETE", "POST", "HEAD"));
        quiz.adicionarPergunta(pergunta("Qual planeta é conhecido como Planeta Vermelho?", 3,
                "Vênus", "Júpiter", "Saturno", "Marte"));
        quizRepository.save(quiz);

        log.info("Dados de demonstração criados. Login: {} / {}", EMAIL_DEMO, SENHA_DEMO);
    }

    private static Pergunta pergunta(String enunciado, int indiceCorreta, String... alternativas) {
        Pergunta pergunta = new Pergunta(enunciado, 20);
        for (int i = 0; i < alternativas.length; i++) {
            pergunta.adicionarAlternativa(new Alternativa(alternativas[i], i == indiceCorreta));
        }
        return pergunta;
    }
}
