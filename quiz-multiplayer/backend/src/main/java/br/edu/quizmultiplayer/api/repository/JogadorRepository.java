package br.edu.quizmultiplayer.api.repository;

import br.edu.quizmultiplayer.api.domain.Jogador;
import java.time.Instant;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface JogadorRepository extends JpaRepository<Jogador, Long> {

    List<Jogador> findBySalaIdOrderByPontuacaoDescEntrouEmAsc(Long salaId);

    Optional<Jogador> findByToken(String token);

    boolean existsBySalaIdAndApelidoIgnoreCase(Long salaId, String apelido);

    long countBySalaId(Long salaId);

    /**
     * Grava apenas a coluna de atividade, sem regravar pontuação nem sequência. Assim, uma
     * consulta de estado concorrente com uma resposta nunca sobrescreve os pontos recém-somados.
     */
    @Modifying
    @Query("""
            update Jogador j set j.ultimaAtividadeEm = :agora
            where j.id = :jogadorId
              and (j.ultimaAtividadeEm is null or j.ultimaAtividadeEm < :gravarSeAnteriorA)
            """)
    int registrarAtividade(@Param("jogadorId") Long jogadorId,
                           @Param("agora") Instant agora,
                           @Param("gravarSeAnteriorA") Instant gravarSeAnteriorA);

    /** Jogadores ainda conectados (com atividade recente) que não responderam à pergunta. */
    @Query("""
            select count(j) from Jogador j
            where j.sala.id = :salaId
              and j.ultimaAtividadeEm >= :ativoDesde
              and j.id not in (select r.jogador.id from Resposta r where r.pergunta.id = :perguntaId)
            """)
    long contarAtivosSemResposta(@Param("salaId") Long salaId,
                                 @Param("perguntaId") Long perguntaId,
                                 @Param("ativoDesde") Instant ativoDesde);

    /** Quem não respondeu à pergunta perde a sequência de acertos. */
    @Modifying
    @Query("""
            update Jogador j set j.sequenciaAcertos = 0
            where j.sala.id = :salaId
              and j.id not in (select r.jogador.id from Resposta r where r.pergunta.id = :perguntaId)
            """)
    int zerarSequenciaDeQuemNaoRespondeu(@Param("salaId") Long salaId, @Param("perguntaId") Long perguntaId);
}
