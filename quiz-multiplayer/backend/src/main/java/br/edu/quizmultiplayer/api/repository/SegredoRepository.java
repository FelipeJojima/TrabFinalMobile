package br.edu.quizmultiplayer.api.repository;

import br.edu.quizmultiplayer.api.domain.SegredoArmazenado;
import org.springframework.data.jpa.repository.JpaRepository;

public interface SegredoRepository extends JpaRepository<SegredoArmazenado, String> {
}
