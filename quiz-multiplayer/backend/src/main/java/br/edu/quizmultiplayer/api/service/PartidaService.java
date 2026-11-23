package br.edu.quizmultiplayer.api.service;

import br.edu.quizmultiplayer.api.domain.Alternativa;
import br.edu.quizmultiplayer.api.domain.Jogador;
import br.edu.quizmultiplayer.api.domain.Pergunta;
import br.edu.quizmultiplayer.api.domain.Resposta;
import br.edu.quizmultiplayer.api.domain.Sala;
import br.edu.quizmultiplayer.api.domain.StatusSala;
import br.edu.quizmultiplayer.api.dto.sala.EstadoSalaResponse;
import br.edu.quizmultiplayer.api.dto.sala.RespostaRegistradaResponse;
import br.edu.quizmultiplayer.api.exception.AcessoNegadoException;
import br.edu.quizmultiplayer.api.exception.ConflitoException;
import br.edu.quizmultiplayer.api.exception.RecursoNaoEncontradoException;
import br.edu.quizmultiplayer.api.exception.RegraNegocioException;
import br.edu.quizmultiplayer.api.repository.JogadorRepository;
import br.edu.quizmultiplayer.api.repository.RespostaRepository;
import br.edu.quizmultiplayer.api.repository.SalaRepository;
import jakarta.persistence.EntityManager;
import jakarta.persistence.LockModeType;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.Optional;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Regras da partida em andamento. O servidor é a fonte da verdade: ele decide qual pergunta
 * está ativa, se o tempo acabou, se a resposta chegou no prazo e quantos pontos ela vale.
 *
 * <p><b>Ordem de travas.</b> Toda operação que grava trava primeiro a linha da sala e só
 * depois grava linhas de jogadores. Manter essa ordem em todos os métodos impede deadlocks.
 */
@Service
public class PartidaService {

    /**
     * Um jogador sem nenhuma requisição nesse intervalo é considerado desconectado e deixa de
     * segurar a pergunta aberta. O app consulta o estado a cada segundo, então 10 s dá folga
     * para oscilações de rede.
     */
    static final Duration JANELA_DE_ATIVIDADE = Duration.ofSeconds(10);

    private final SalaRepository salaRepository;
    private final JogadorRepository jogadorRepository;
    private final RespostaRepository respostaRepository;
    private final PontuacaoService pontuacaoService;
    private final EstadoSalaAssembler assembler;
    private final CacheDeEncerramento cacheDeEncerramento;
    private final EntityManager entityManager;
    private final Clock clock;

    public PartidaService(SalaRepository salaRepository, JogadorRepository jogadorRepository,
                          RespostaRepository respostaRepository, PontuacaoService pontuacaoService,
                          EstadoSalaAssembler assembler, CacheDeEncerramento cacheDeEncerramento,
                          EntityManager entityManager, Clock clock) {
        this.salaRepository = salaRepository;
        this.jogadorRepository = jogadorRepository;
        this.respostaRepository = respostaRepository;
        this.pontuacaoService = pontuacaoService;
        this.assembler = assembler;
        this.cacheDeEncerramento = cacheDeEncerramento;
        this.entityManager = entityManager;
        this.clock = clock;
    }

    @Transactional
    public EstadoSalaResponse iniciar(String codigo, Long usuarioId) {
        Instant agora = Instant.now(clock);
        Sala sala = buscarComBloqueio(codigo);
        validarAnfitriao(sala, usuarioId);
        if (jogadorRepository.countBySalaId(sala.getId()) == 0) {
            throw new RegraNegocioException("É necessário pelo menos um jogador para iniciar a partida.");
        }
        sala.iniciar(agora);
        return montarEstado(sala, null, agora);
    }

    /**
     * Ação única do anfitrião para "seguir em frente": encerra a pergunta aberta ou, se o
     * resultado já está sendo exibido, abre a próxima pergunta (ou finaliza a partida).
     *
     * @param versaoVista versão do estado que o anfitrião estava vendo; se a sala mudou desde
     *                    então (ex.: o tempo acabou), a ação é recusada para não pular etapas.
     */
    @Transactional
    public EstadoSalaResponse avancar(String codigo, Long versaoVista, Long usuarioId) {
        Instant agora = Instant.now(clock);
        Sala sala = buscarComBloqueio(codigo);
        validarAnfitriao(sala, usuarioId);
        if (versaoVista != null && !versaoVista.equals(sala.getVersao())) {
            throw new ConflitoException("O estado da sala mudou desde a sua última atualização. Tente novamente.");
        }
        if (sala.getStatus() == StatusSala.PERGUNTA_ATIVA) {
            encerrarPergunta(sala);
        } else {
            sala.avancar(agora);
        }
        return montarEstado(sala, null, agora);
    }

    /** O anfitrião encerra a partida antes do fim; a pontuação atual vira o resultado final. */
    @Transactional
    public EstadoSalaResponse encerrarPartida(String codigo, Long usuarioId) {
        Instant agora = Instant.now(clock);
        Sala sala = buscarComBloqueio(codigo);
        validarAnfitriao(sala, usuarioId);
        sala.encerrarPartida();
        cacheDeEncerramento.invalidar(sala.getId());
        return montarEstado(sala, null, agora);
    }

    @Transactional
    public RespostaRegistradaResponse responder(String codigo, String tokenJogador, Long alternativaId) {
        Instant agora = Instant.now(clock);
        Sala sala = buscarComBloqueio(codigo);
        Jogador jogador = buscarJogadorDaSala(sala, tokenJogador);
        jogador.registrarAtividade(agora); // seguro: a sala já está travada (ordem sala → jogador)

        // As validações vêm antes de qualquer alteração: como a exceção desfaz a transação,
        // encerrar a pergunta aqui seria descartado. Quem encerra é a próxima consulta de estado.
        if (sala.getStatus() != StatusSala.PERGUNTA_ATIVA) {
            throw new RegraNegocioException("Não há pergunta aberta para respostas no momento.");
        }
        if (sala.tempoEsgotado(agora)) {
            throw new RegraNegocioException("Tempo esgotado para esta pergunta.");
        }
        Pergunta pergunta = sala.perguntaAtual().orElseThrow();
        Alternativa alternativa = pergunta.getAlternativas().stream()
                .filter(a -> a.getId().equals(alternativaId))
                .findFirst()
                .orElseThrow(() -> new RegraNegocioException("A alternativa informada não pertence à pergunta atual."));
        if (respostaRepository.existsByJogadorIdAndPerguntaId(jogador.getId(), pergunta.getId())) {
            throw new ConflitoException("Você já respondeu esta pergunta.");
        }

        // O tempo gasto é medido pelo servidor; o app nunca informa quanto demorou.
        long tempoGastoMs = sala.tempoDecorridoMs(agora);
        ResultadoPontuacao resultado = pontuacaoService.calcular(
                alternativa.isCorreta(), tempoGastoMs, pergunta.tempoLimite().toMillis(), jogador.getSequenciaAcertos());
        jogador.registrarPontuacao(resultado.pontos(), resultado.novaSequencia());
        respostaRepository.save(new Resposta(jogador, pergunta, alternativa, tempoGastoMs, resultado.pontos(), agora));
        cacheDeEncerramento.invalidar(sala.getId());

        if (todosOsAtivosResponderam(sala, pergunta, agora)) {
            encerrarPergunta(sala);
        }
        return new RespostaRegistradaResponse(pergunta.getId(), alternativa.getId(), "Resposta registrada.");
    }

    /**
     * Consultado a cada segundo por todos os aparelhos. Na grande maioria das vezes é só leitura,
     * sem bloqueio. A linha da sala só é travada quando há uma transição a gravar: o tempo acabou
     * ou todos os jogadores ainda conectados já responderam (ex.: alguém saiu do jogo).
     *
     * <p>Observação de design: este GET pode mudar o estado da sala (encerrar a pergunta).
     * É seguro repetir a chamada, pois o resultado depende apenas do relógio, e isso evita manter
     * timers no servidor.
     */
    @Transactional
    public EstadoSalaResponse obterEstado(String codigo, String tokenJogador) {
        Instant agora = Instant.now(clock);
        Sala sala = salaRepository.findByCodigo(GeradorCodigoSala.normalizar(codigo))
                .orElseThrow(() -> new RecursoNaoEncontradoException("Sala não encontrada."));
        Jogador jogador = tokenJogador == null || tokenJogador.isBlank() ? null : buscarJogadorDaSala(sala, tokenJogador);

        if (deveEncerrarPergunta(sala, agora, true)) {
            // Trava e recarrega a sala; outra requisição pode ter feito a transição enquanto esperávamos.
            // A segunda checagem ignora o cache: só se encerra com base no estado atual do banco.
            entityManager.refresh(sala, LockModeType.PESSIMISTIC_WRITE);
            if (deveEncerrarPergunta(sala, agora, false)) {
                encerrarPergunta(sala);
            }
        }
        if (jogador != null) {
            // Por último e só nesta coluna: nunca sobrescreve pontos e respeita a ordem sala → jogador.
            jogadorRepository.registrarAtividade(
                    jogador.getId(), agora, agora.minus(Jogador.INTERVALO_MINIMO_ATIVIDADE));
        }
        return montarEstado(sala, jogador, agora);
    }

    private void encerrarPergunta(Sala sala) {
        Pergunta pergunta = sala.perguntaAtual().orElseThrow();
        sala.encerrarPerguntaAtual();
        cacheDeEncerramento.invalidar(sala.getId());
        jogadorRepository.zerarSequenciaDeQuemNaoRespondeu(sala.getId(), pergunta.getId());
    }

    private boolean deveEncerrarPergunta(Sala sala, Instant agora, boolean podeUsarCache) {
        if (sala.getStatus() != StatusSala.PERGUNTA_ATIVA) {
            return false;
        }
        if (sala.tempoEsgotado(agora)) {
            return true;
        }
        Pergunta pergunta = sala.perguntaAtual().orElseThrow();
        if (podeUsarCache) {
            Optional<Boolean> emCache = cacheDeEncerramento.consultar(sala.getId(), pergunta.getId(), agora);
            if (emCache.isPresent()) {
                return emCache.get();
            }
        }
        // Encerramento antecipado exige ao menos uma resposta: se todos parecerem desconectados
        // (queda geral de rede, por exemplo), a pergunta espera o tempo normal.
        boolean podeEncerrar = respostaRepository.contarRespostasDaPergunta(pergunta.getId(), sala.getId()) > 0
                && todosOsAtivosResponderam(sala, pergunta, agora);
        cacheDeEncerramento.guardar(sala.getId(), pergunta.getId(), agora, podeEncerrar);
        return podeEncerrar;
    }

    /** Jogadores desconectados não seguram a pergunta: basta que os conectados tenham respondido. */
    private boolean todosOsAtivosResponderam(Sala sala, Pergunta pergunta, Instant agora) {
        Instant ativoDesde = agora.minus(JANELA_DE_ATIVIDADE);
        return jogadorRepository.contarAtivosSemResposta(sala.getId(), pergunta.getId(), ativoDesde) == 0;
    }

    /** Sincroniza com o banco antes de montar a resposta, para que a versão devolvida já seja a nova. */
    private EstadoSalaResponse montarEstado(Sala sala, Jogador jogador, Instant agora) {
        salaRepository.flush();
        return assembler.montar(sala, jogador, agora);
    }

    private Sala buscarComBloqueio(String codigo) {
        return salaRepository.buscarPorCodigoComBloqueio(GeradorCodigoSala.normalizar(codigo))
                .orElseThrow(() -> new RecursoNaoEncontradoException("Sala não encontrada."));
    }

    private Jogador buscarJogadorDaSala(Sala sala, String token) {
        return jogadorRepository.findByToken(token)
                .filter(jogador -> jogador.getSala().getId().equals(sala.getId()))
                .orElseThrow(() -> new AcessoNegadoException("Token de jogador inválido para esta sala."));
    }

    private static void validarAnfitriao(Sala sala, Long usuarioId) {
        if (!sala.pertenceAoAnfitriao(usuarioId)) {
            throw new AcessoNegadoException("Apenas o anfitrião pode controlar a partida.");
        }
    }
}
