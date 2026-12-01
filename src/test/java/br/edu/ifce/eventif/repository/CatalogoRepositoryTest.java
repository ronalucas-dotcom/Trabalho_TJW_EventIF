package br.edu.ifce.eventif.repository;

import br.edu.ifce.eventif.dto.AtividadeDisponivel;
import br.edu.ifce.eventif.model.*;
import java.time.LocalDate;
import java.util.List;
import java.util.Set;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.orm.jpa.DataJpaTest;
import org.springframework.boot.test.autoconfigure.orm.jpa.TestEntityManager;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.test.context.ActiveProfiles;

import static org.assertj.core.api.Assertions.assertThat;

@DataJpaTest(showSql = false)
@ActiveProfiles("test")
class CatalogoRepositoryTest {
    @Autowired TestEntityManager dados;
    @Autowired EventoRepository eventos;
    @Autowired AtividadeRepository atividades;
    private final LocalDate data = LocalDate.of(2027, 7, 15);

    private Usuario usuario(String email) {
        return dados.persist(new Usuario("Pessoa de teste", email, "hash", Set.of()));
    }

    private Evento evento(String titulo, Categoria categoria, Usuario organizador, StatusEvento status) {
        Evento evento = new Evento(titulo, "Programação", "Campus", data, data, categoria, organizador);
        if (status == StatusEvento.PUBLICADO) evento.publicar();
        if (status == StatusEvento.ENCERRADO) evento.encerrar();
        return dados.persist(evento);
    }

    @Test
    void filtraCategoriaEPaginaSomenteEventosPublicadosEmOrdemEstavel() {
        Usuario organizador = usuario("coordenador@example.test");
        Categoria cursos = dados.persist(new Categoria("Cursos"));
        Categoria jornadas = dados.persist(new Categoria("Jornadas"));
        evento("Rascunho", cursos, organizador, StatusEvento.RASCUNHO);
        evento("Encerrado", cursos, organizador, StatusEvento.ENCERRADO);
        evento("Outra categoria", jornadas, organizador, StatusEvento.PUBLICADO);
        evento("Primeiro", cursos, organizador, StatusEvento.PUBLICADO);
        evento("Segundo", cursos, organizador, StatusEvento.PUBLICADO);
        dados.flush();
        dados.clear();

        PageRequest segundaPagina = PageRequest.of(1, 1, Sort.by("dataInicio", "id"));
        Page<Evento> resultado = eventos.findByStatusAndCategoriaId(StatusEvento.PUBLICADO,
            cursos.getId(), segundaPagina);
        assertThat(resultado.getTotalElements()).isEqualTo(2);
        assertThat(resultado.getContent()).extracting(Evento::getTitulo).containsExactly("Segundo");
        assertThat(eventos.findByStatus(StatusEvento.PUBLICADO, segundaPagina).getTotalElements()).isEqualTo(3);
    }

    @Test
    void agregaVagasDeCadaAtividadeInclusiveSemInscricoes() {
        Usuario coordenador = usuario("coordenador@example.test");
        Usuario participante = usuario("aluna@example.test");
        Categoria categoria = dados.persist(new Categoria("Jornadas"));
        Evento jornada = evento("Jornada de Pesquisa", categoria, coordenador, StatusEvento.PUBLICADO);
        Atividade abertura = dados.persist(new Atividade("Abertura", TipoAtividade.PALESTRA, "Docente",
            data.atTime(8, 0), data.atTime(10, 0), 2, 2, jornada));
        dados.persist(new Atividade("Oficina", TipoAtividade.OFICINA, "Docente",
            data.atTime(10, 0), data.atTime(12, 0), 2, 8, jornada));
        dados.persist(new Inscricao(participante, abertura, data.minusDays(1).atStartOfDay()));
        dados.flush();
        dados.clear();

        List<AtividadeDisponivel> disponiveis = atividades.consultarDisponiveis(jornada.getId(), StatusEvento.PUBLICADO);
        assertThat(disponiveis).extracting(AtividadeDisponivel::vagasRestantes).containsExactly(1L, 8L);
        assertThat(atividades.existeForaDoPeriodo(jornada.getId(), data, data)).isFalse();
        assertThat(atividades.existeForaDoPeriodo(jornada.getId(), data.plusDays(1), data.plusDays(1))).isTrue();
    }
}
