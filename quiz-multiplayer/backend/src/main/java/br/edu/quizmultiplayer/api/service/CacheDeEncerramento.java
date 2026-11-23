package br.edu.quizmultiplayer.api.service;

import java.time.Duration;
import java.time.Instant;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ConcurrentMap;
import org.springframework.stereotype.Component;

/**
 * Guarda por alguns instantes a resposta de "a pergunta já pode encerrar antes do tempo?".
 *
 * <p>Cada jogador consulta o estado uma vez por segundo, e essa verificação custa duas
 * consultas ao banco. Com o cache, uma sala com N jogadores faz a verificação cerca de uma
 * vez por intervalo de validade, e não N vezes por segundo.
 *
 * <p>O cache só pode atrasar um encerramento antecipado (no máximo pela validade), nunca
 * causar um encerramento indevido: quem decide encerrar sempre confere de novo no banco,
 * com a sala travada. Respostas e encerramentos invalidam a entrada da sala na hora.
 * Por ser local à instância, com várias instâncias da API cada uma tem o seu cache,
 * o que mantém essas mesmas garantias.
 */
@Component
public class CacheDeEncerramento {

    static final Duration VALIDADE = Duration.ofMillis(800);

    private final ConcurrentMap<Long, Entrada> porSala = new ConcurrentHashMap<>();

    private record Entrada(Long perguntaId, Instant calculadoEm, boolean podeEncerrar) {
    }

    public Optional<Boolean> consultar(Long salaId, Long perguntaId, Instant agora) {
        Entrada entrada = porSala.get(salaId);
        if (entrada == null
                || !entrada.perguntaId().equals(perguntaId)
                || Duration.between(entrada.calculadoEm(), agora).compareTo(VALIDADE) >= 0) {
            return Optional.empty();
        }
        return Optional.of(entrada.podeEncerrar());
    }

    public void guardar(Long salaId, Long perguntaId, Instant agora, boolean podeEncerrar) {
        porSala.put(salaId, new Entrada(perguntaId, agora, podeEncerrar));
    }

    public void invalidar(Long salaId) {
        porSala.remove(salaId);
    }
}
