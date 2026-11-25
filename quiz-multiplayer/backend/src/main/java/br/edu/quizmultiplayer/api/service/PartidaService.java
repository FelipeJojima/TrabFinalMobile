package br.edu.quizmultiplayer.api.service;

import br.edu.quizmultiplayer.api.domain.Alternativa;
import br.edu.quizmultiplayer.api.domain.Jogador;
import br.edu.quizmultiplayer.api.domain.Pergunta;
import br.edu.quizmultiplayer.api.domain.Resposta;
import br.edu.quizmultiplayer.api.domain.Sala;
import br.edu.quizmultiplayer.api.domain.StatusSala;
import br.edu.quizmultiplayer.api.dto.sala.EstadoSalaResponse;
import br.edu.quizmultiplayer.api.dto.sala.RespostaRegistradaResponse;
import br.edu.quizmultiplayer.api.exception.NegocioException;
import br.edu.quizmultiplayer.api.repository.JogadorRepository;
import br.edu.quizmultiplayer.api.repository.RespostaRepository;
import br.edu.quizmultiplayer.api.repository.SalaRepository;
import jakarta.persistence.EntityManager;
import jakarta.persistence.LockModeType;
import java.time.Clock;
import java.time.Instant;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Regras da partida em andamento. O servidor é a fonte da verdade: ele decide qual pergunta
 * está ativa, se o tempo acabou, se a resposta chegou no prazo e quantos pontos ela vale.
 *
 * <p>Operações que alteram a sala a carregam com bloqueio ({@code SELECT ... FOR UPDATE}), então
 * são processadas uma de cada vez. A consulta de estado, feita a cada segundo por todos os
 * aparelhos, é só leitura e trava a sala apenas no momento de encerrar uma pergunta vencida.
 */
@Service
public class PartidaService {

    private final SalaRepository salaRepository;
    private final JogadorRepository jogadorRepository;
    private final RespostaRepository respostaRepository;
    private final PontuacaoService pontuacaoService;
    private final EstadoSalaAssembler assembler;
    private final EntityManager entityManager;
    private final Clock clock;

    public PartidaService(SalaRepository salaRepository, JogadorRepository jogadorRepository,
                          RespostaRepository respostaRepository, PontuacaoService pontuacaoService,
                          EstadoSalaAssembler assembler, EntityManager entityManager, Clock clock) {
        this.salaRepository = salaRepository;
        this.jogadorRepository = jogadorRepository;
        this.respostaRepository = respostaRepository;
        this.pontuacaoService = pontuacaoService;
        this.assembler = assembler;
        this.entityManager = entityManager;
        this.clock = clock;
    }

    @Transactional
    public EstadoSalaResponse iniciar(String codigo, Long usuarioId) {
        Instant agora = Instant.now(clock);
        Sala sala = buscarComBloqueio(codigo);
        validarAnfitriao(sala, usuarioId);
        if (jogadorRepository.countBySalaId(sala.getId()) == 0) {
            throw NegocioException.regraViolada("É necessário pelo menos um jogador para iniciar a partida.");
        }
        sala.iniciar(agora);
        return montarEstado(sala, null, agora);
    }

    /**
     * O anfitrião encerra a pergunta antes do tempo. Se ela já tiver encerrado (tempo esgotado
     * ou todos responderam), nada muda e a API devolve o estado atual, sem erro.
     */
    @Transactional
    public EstadoSalaResponse encerrarPergunta(String codigo, Long usuarioId) {
        Instant agora = Instant.now(clock);
        Sala sala = buscarComBloqueio(codigo);
        validarAnfitriao(sala, usuarioId);
        if (sala.getStatus() == StatusSala.PERGUNTA_ATIVA) {
            sala.encerrarPerguntaAtual(agora);
        }
        return montarEstado(sala, null, agora);
    }

    @Transactional
    public RespostaRegistradaResponse responder(String codigo, String tokenJogador, Long alternativaId) {
        Instant agora = Instant.now(clock);
        Sala sala = buscarComBloqueio(codigo);
        Jogador jogador = buscarJogadorDaSala(sala, tokenJogador);

        if (sala.getStatus() != StatusSala.PERGUNTA_ATIVA) {
            throw NegocioException.regraViolada("Não há pergunta aberta para respostas no momento.");
        }
        if (sala.tempoEsgotado(agora)) {
            throw NegocioException.regraViolada("Tempo esgotado para esta pergunta.");
        }
        Pergunta pergunta = sala.perguntaAtual().orElseThrow();
        Alternativa alternativa = pergunta.getAlternativas().stream()
                .filter(a -> a.getId().equals(alternativaId))
                .findFirst()
                .orElseThrow(() -> NegocioException.regraViolada("A alternativa informada não pertence à pergunta atual."));
        if (respostaRepository.existsByJogadorIdAndPerguntaId(jogador.getId(), pergunta.getId())) {
            throw NegocioException.conflito("Você já respondeu esta pergunta.");
        }

        // O tempo gasto é medido pelo servidor; o app nunca informa quanto demorou.
        long tempoGastoMs = sala.tempoDecorridoMs(agora);
        int pontos = pontuacaoService.calcular(alternativa.isCorreta(), tempoGastoMs, pergunta.tempoLimite().toMillis());
        jogador.adicionarPontos(pontos);
        respostaRepository.save(new Resposta(jogador, pergunta, alternativa, tempoGastoMs, pontos, agora));

        if (todosResponderam(sala, pergunta)) {
            sala.encerrarPerguntaAtual(agora);
        }
        return new RespostaRegistradaResponse(pergunta.getId(), alternativa.getId(), "Resposta registrada.");
    }

    /**
     * Consultado a cada segundo pelos aparelhos. É aqui que as transições pelo relógio acontecem:
     * a pergunta cujo tempo acabou é encerrada e, terminado o intervalo de resultado, a próxima
     * pergunta é aberta. Assim o servidor não precisa de timers, e repetir a chamada é seguro,
     * porque o resultado depende apenas do relógio.
     */
    @Transactional
    public EstadoSalaResponse obterEstado(String codigo, String tokenJogador) {
        Instant agora = Instant.now(clock);
        Sala sala = salaRepository.findByCodigo(GeradorCodigoSala.normalizar(codigo))
                .orElseThrow(() -> NegocioException.naoEncontrado("Sala não encontrada."));
        Jogador jogador = tokenJogador == null || tokenJogador.isBlank() ? null : buscarJogadorDaSala(sala, tokenJogador);
        if (sala.possuiTransicaoPendente(agora)) {
            // Só aqui é preciso gravar: trava e relê a sala, porque outra consulta pode ter
            // feito a transição enquanto esperávamos a trava.
            entityManager.refresh(sala, LockModeType.PESSIMISTIC_WRITE);
            sala.atualizarPeloRelogio(agora);
        }
        return montarEstado(sala, jogador, agora);
    }

    private boolean todosResponderam(Sala sala, Pergunta pergunta) {
        long respostas = respostaRepository.contarRespostasDaPergunta(pergunta.getId(), sala.getId());
        return respostas >= jogadorRepository.countBySalaId(sala.getId());
    }

    private EstadoSalaResponse montarEstado(Sala sala, Jogador jogador, Instant agora) {
        return assembler.montar(sala, jogador, agora);
    }

    private Sala buscarComBloqueio(String codigo) {
        return salaRepository.buscarPorCodigoComBloqueio(GeradorCodigoSala.normalizar(codigo))
                .orElseThrow(() -> NegocioException.naoEncontrado("Sala não encontrada."));
    }

    private Jogador buscarJogadorDaSala(Sala sala, String token) {
        return jogadorRepository.findByToken(token)
                .filter(jogador -> jogador.getSala().getId().equals(sala.getId()))
                .orElseThrow(() -> NegocioException.acessoNegado("Token de jogador inválido para esta sala."));
    }

    private static void validarAnfitriao(Sala sala, Long usuarioId) {
        if (!sala.pertenceAoAnfitriao(usuarioId)) {
            throw NegocioException.acessoNegado("Apenas o anfitrião pode controlar a partida.");
        }
    }
}
