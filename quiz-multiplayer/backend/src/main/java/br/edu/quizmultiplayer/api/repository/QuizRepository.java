package br.edu.quizmultiplayer.api.repository;

import br.edu.quizmultiplayer.api.domain.Quiz;
import br.edu.quizmultiplayer.api.dto.quiz.QuizResumoResponse;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface QuizRepository extends JpaRepository<Quiz, Long> {

    /** Lista os quizzes já com a contagem de perguntas, em uma única consulta (sem carregar as perguntas). */
    @Query("""
            select new br.edu.quizmultiplayer.api.dto.quiz.QuizResumoResponse(q.id, q.titulo, q.descricao, count(p))
            from Quiz q left join q.perguntas p
            where q.autor.id = :autorId
            group by q.id, q.titulo, q.descricao, q.criadoEm
            order by q.criadoEm desc
            """)
    List<QuizResumoResponse> listarResumos(@Param("autorId") Long autorId);
}
