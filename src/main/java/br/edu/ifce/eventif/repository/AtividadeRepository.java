package br.edu.ifce.eventif.repository;

import br.edu.ifce.eventif.dto.AtividadeDisponivel;
import br.edu.ifce.eventif.model.Atividade;
import br.edu.ifce.eventif.model.StatusEvento;
import jakarta.persistence.LockModeType;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.*;

public interface AtividadeRepository extends JpaRepository<Atividade, Long> {
    List<Atividade> findByEventoIdOrderByInicioAscIdAsc(long eventoId);

    @Query("""
        select new br.edu.ifce.eventif.dto.AtividadeDisponivel(a, a.vagas - count(i))
        from Atividade a left join a.inscricoes i
        where a.evento.id = :eventoId and a.evento.status = :status
        group by a order by a.inicio, a.id
        """)
    List<AtividadeDisponivel> consultarDisponiveis(long eventoId, StatusEvento status);

    @Query("""
        select count(a) > 0 from Atividade a where a.evento.id = :eventoId
        and (cast(a.inicio as LocalDate) < :inicio or cast(a.fim as LocalDate) > :fim)
        """)
    boolean existeForaDoPeriodo(long eventoId, LocalDate inicio, LocalDate fim);

    @Query("select a.evento.id from Atividade a where a.id = :atividadeId")
    Optional<Long> buscarEventoId(Long atividadeId);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select a from Atividade a where a.id = :id")
    Optional<Atividade> buscarComBloqueio(Long id);
}
