package br.edu.quizmultiplayer.api.repository;

import br.edu.quizmultiplayer.api.domain.Jogador;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

public interface JogadorRepository extends JpaRepository<Jogador, Long> {

    List<Jogador> findBySalaIdOrderByPontuacaoDescEntrouEmAsc(Long salaId);

    Optional<Jogador> findByToken(String token);

    boolean existsBySalaIdAndApelidoIgnoreCase(Long salaId, String apelido);

    long countBySalaId(Long salaId);
}
