package br.edu.quizmultiplayer.api.repository;

import br.edu.quizmultiplayer.api.domain.Sala;
import jakarta.persistence.LockModeType;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface SalaRepository extends JpaRepository<Sala, Long> {

    Optional<Sala> findByCodigo(String codigo);

    boolean existsByCodigo(String codigo);

    boolean existsByQuizId(Long quizId);

    /**
     * Carrega a sala travando a linha até o fim da transação. Assim, respostas simultâneas,
     * consultas de estado e ações do anfitrião são processadas uma de cada vez por sala.
     */
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select s from Sala s where s.codigo = :codigo")
    Optional<Sala> buscarPorCodigoComBloqueio(@Param("codigo") String codigo);
}
