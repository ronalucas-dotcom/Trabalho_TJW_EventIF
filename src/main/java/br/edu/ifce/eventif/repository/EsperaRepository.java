package br.edu.ifce.eventif.repository;

import br.edu.ifce.eventif.model.Espera;
import br.edu.ifce.eventif.model.StatusEvento;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

public interface EsperaRepository extends JpaRepository<Espera, Long> {
    Optional<Espera> findByUsuarioIdAndAtividadeId(long usuarioId, long atividadeId);
    List<Espera> findByAtividadeIdOrderById(long atividadeId);

    @EntityGraph(attributePaths = {"atividade", "atividade.evento"})
    List<Espera> findByUsuarioEmailAndAtividadeEventoStatusAndAtividadeInicioAfterOrderById(
        String email, StatusEvento status, LocalDateTime agora);
}
