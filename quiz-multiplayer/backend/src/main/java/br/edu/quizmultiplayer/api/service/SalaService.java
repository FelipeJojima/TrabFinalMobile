package br.edu.quizmultiplayer.api.service;

import br.edu.quizmultiplayer.api.domain.Jogador;
import br.edu.quizmultiplayer.api.domain.Quiz;
import br.edu.quizmultiplayer.api.domain.Sala;
import br.edu.quizmultiplayer.api.domain.StatusSala;
import br.edu.quizmultiplayer.api.dto.sala.CriarSalaRequest;
import br.edu.quizmultiplayer.api.dto.sala.EntrarSalaRequest;
import br.edu.quizmultiplayer.api.dto.sala.EntrarSalaResponse;
import br.edu.quizmultiplayer.api.dto.sala.JogadorResumoResponse;
import br.edu.quizmultiplayer.api.dto.sala.SalaCriadaResponse;
import br.edu.quizmultiplayer.api.exception.AcessoNegadoException;
import br.edu.quizmultiplayer.api.exception.ConflitoException;
import br.edu.quizmultiplayer.api.exception.RecursoNaoEncontradoException;
import br.edu.quizmultiplayer.api.exception.RegraNegocioException;
import br.edu.quizmultiplayer.api.repository.JogadorRepository;
import br.edu.quizmultiplayer.api.repository.QuizRepository;
import br.edu.quizmultiplayer.api.repository.SalaRepository;
import br.edu.quizmultiplayer.api.repository.UsuarioRepository;
import java.time.Clock;
import java.time.Instant;
import java.util.List;
import java.util.UUID;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** Criação de salas, entrada de jogadores e ranking. */
@Service
public class SalaService {

    private static final int TENTATIVAS_CODIGO = 10;

    private final SalaRepository salaRepository;
    private final QuizRepository quizRepository;
    private final UsuarioRepository usuarioRepository;
    private final JogadorRepository jogadorRepository;
    private final GeradorCodigoSala geradorCodigo;
    private final EstadoSalaAssembler assembler;
    private final Clock clock;

    public SalaService(SalaRepository salaRepository, QuizRepository quizRepository,
                       UsuarioRepository usuarioRepository, JogadorRepository jogadorRepository,
                       GeradorCodigoSala geradorCodigo, EstadoSalaAssembler assembler, Clock clock) {
        this.salaRepository = salaRepository;
        this.quizRepository = quizRepository;
        this.usuarioRepository = usuarioRepository;
        this.jogadorRepository = jogadorRepository;
        this.geradorCodigo = geradorCodigo;
        this.assembler = assembler;
        this.clock = clock;
    }

    @Transactional
    public SalaCriadaResponse criar(CriarSalaRequest request, Long usuarioId) {
        Quiz quiz = quizRepository.findById(request.quizId())
                .orElseThrow(() -> new RecursoNaoEncontradoException("Quiz não encontrado."));
        if (!quiz.pertenceA(usuarioId)) {
            throw new AcessoNegadoException("Você só pode abrir salas com os seus próprios quizzes.");
        }
        if (quiz.getPerguntas().isEmpty()) {
            throw new RegraNegocioException("O quiz precisa ter ao menos uma pergunta.");
        }
        Sala sala = new Sala(gerarCodigoUnico(), quiz, usuarioRepository.getReferenceById(usuarioId), Instant.now(clock));
        salaRepository.save(sala);
        return new SalaCriadaResponse(sala.getCodigo(), quiz.getId(), quiz.getTitulo());
    }

    @Transactional
    public EntrarSalaResponse entrar(String codigo, EntrarSalaRequest request) {
        // O bloqueio impede que alguém entre no mesmo instante em que o anfitrião inicia a partida.
        Sala sala = salaRepository.buscarPorCodigoComBloqueio(GeradorCodigoSala.normalizar(codigo))
                .orElseThrow(() -> new RecursoNaoEncontradoException("Sala não encontrada. Confira o código."));
        if (sala.getStatus() != StatusSala.AGUARDANDO_JOGADORES) {
            throw new ConflitoException("Esta partida já começou ou foi encerrada.");
        }
        String apelido = request.apelido().trim();
        if (jogadorRepository.existsBySalaIdAndApelidoIgnoreCase(sala.getId(), apelido)) {
            throw new ConflitoException("Já existe um jogador com esse apelido na sala.");
        }
        Jogador jogador = jogadorRepository.save(
                new Jogador(sala, apelido, UUID.randomUUID().toString(), Instant.now(clock)));
        return new EntrarSalaResponse(jogador.getId(), jogador.getApelido(), jogador.getToken(), sala.getCodigo());
    }

    @Transactional(readOnly = true)
    public List<JogadorResumoResponse> ranking(String codigo) {
        Sala sala = salaRepository.findByCodigo(GeradorCodigoSala.normalizar(codigo))
                .orElseThrow(() -> new RecursoNaoEncontradoException("Sala não encontrada."));
        return assembler.ranking(sala);
    }

    private String gerarCodigoUnico() {
        for (int i = 0; i < TENTATIVAS_CODIGO; i++) {
            String codigo = geradorCodigo.gerar();
            if (!salaRepository.existsByCodigo(codigo)) {
                return codigo;
            }
        }
        throw new IllegalStateException("Não foi possível gerar um código de sala único");
    }
}
