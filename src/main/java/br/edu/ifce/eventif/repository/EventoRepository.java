package br.edu.ifce.eventif.repository;

import br.edu.ifce.eventif.model.Evento;
import br.edu.ifce.eventif.model.StatusEvento;
import jakarta.persistence.LockModeType;
import java.util.List;
import java.util.Optional;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.*;

public interface EventoRepository extends JpaRepository<Evento, Long> {
    @EntityGraph(attributePaths = {"categoria", "organizador"})
    Page<Evento> findByStatus(StatusEvento status, Pageable pageable);

    @EntityGraph(attributePaths = {"categoria", "organizador"})
    Page<Evento> findByStatusAndCategoriaId(StatusEvento status, long categoriaId, Pageable pageable);

    @EntityGraph(attributePaths = {"categoria", "organizador"})
    List<Evento> findByOrganizadorEmailIgnoreCaseOrderByDataInicioDescIdDesc(String email);

    @EntityGraph(attributePaths = {"categoria", "organizador"})
    Optional<Evento> findOneById(long id);

    @EntityGraph(attributePaths = {"categoria", "organizador"})
    Optional<Evento> findByIdAndStatus(long id, StatusEvento status);

    boolean existsByCategoriaId(long categoriaId);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select e from Evento e where e.id = :id")
    Optional<Evento> buscarComBloqueio(Long id);
}
