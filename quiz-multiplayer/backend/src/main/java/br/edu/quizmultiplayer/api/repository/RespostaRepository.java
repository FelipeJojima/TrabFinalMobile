package br.edu.quizmultiplayer.api.repository;

import br.edu.quizmultiplayer.api.domain.Resposta;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface RespostaRepository extends JpaRepository<Resposta, Long> {

    boolean existsByJogadorIdAndPerguntaId(Long jogadorId, Long perguntaId);

    Optional<Resposta> findByJogadorIdAndPerguntaId(Long jogadorId, Long perguntaId);

    @Query("select count(r) from Resposta r where r.pergunta.id = :perguntaId and r.jogador.sala.id = :salaId")
    long contarRespostasDaPergunta(@Param("perguntaId") Long perguntaId, @Param("salaId") Long salaId);

    @Query("""
            select r.alternativa.id as alternativaId, count(r) as total
            from Resposta r
            where r.pergunta.id = :perguntaId and r.jogador.sala.id = :salaId
            group by r.alternativa.id
            """)
    List<ContagemPorAlternativa> contarPorAlternativa(@Param("perguntaId") Long perguntaId, @Param("salaId") Long salaId);
}
