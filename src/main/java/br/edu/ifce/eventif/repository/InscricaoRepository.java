package br.edu.ifce.eventif.repository;

import br.edu.ifce.eventif.model.Inscricao;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.*;
import org.springframework.data.repository.query.Param;

public interface InscricaoRepository extends JpaRepository<Inscricao, Long> {
    boolean existsByUsuarioIdAndAtividadeId(Long usuarioId, Long atividadeId);
    boolean existsByAtividadeEventoId(Long eventoId);
    boolean existsByAtividadeId(Long atividadeId);
    long countByAtividadeId(Long atividadeId);

    @Query("select i.atividade.id from Inscricao i where i.id = :id")
    Optional<Long> buscarAtividadeId(@Param("id") Long id);

    @EntityGraph(attributePaths = {"atividade", "atividade.evento"})
    List<Inscricao> findByUsuarioEmailOrderByAtividadeInicioDescIdDesc(String email);

    @EntityGraph(attributePaths = "usuario")
    List<Inscricao> findByAtividadeIdOrderByUsuarioNomeAscIdAsc(Long atividadeId);

    @Query("""
        select count(i) from Inscricao i
        where i.usuario.id = :usuarioId and i.atividade.inicio < :fim and i.atividade.fim > :inicio
        """)
    long contarSobreposicoes(@Param("usuarioId") Long usuarioId,
                             @Param("inicio") LocalDateTime inicio, @Param("fim") LocalDateTime fim);

    @Query("""
        select coalesce(sum(i.atividade.cargaHoraria), 0) from Inscricao i
        where i.usuario.id = :usuarioId and i.atividade.evento.id = :eventoId and i.presente = true
        """)
    long somarHorasPresentes(@Param("usuarioId") Long usuarioId, @Param("eventoId") Long eventoId);
}
