package br.edu.ifce.eventif.service;

import br.edu.ifce.eventif.exception.RegraNegocioException;
import br.edu.ifce.eventif.model.*;
import br.edu.ifce.eventif.repository.*;
import java.time.*;
import java.util.*;
import java.util.concurrent.*;
import org.junit.jupiter.api.*;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.orm.jpa.DataJpaTest;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.context.annotation.*;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@DataJpaTest(showSql = false)
@ActiveProfiles("test")
@Import({InscricaoService.class, ListaEsperaService.class, ConcorrenciaInscricaoTest.Tempo.class})
@Transactional(propagation = Propagation.NOT_SUPPORTED)
class ConcorrenciaInscricaoTest {
    private static final LocalDateTime INICIO = LocalDateTime.of(2027, 3, 10, 9, 0);
    @TestConfiguration
    static class Tempo {
        @Bean Clock relogioDosTestes() {
            return Clock.fixed(Instant.parse("2027-03-01T09:00:00Z"), ZoneOffset.UTC);
        }
    }

    @Autowired InscricaoService service;
    @Autowired InscricaoRepository inscricoes;
    @Autowired AtividadeRepository atividades;
    @Autowired EventoRepository eventos;
    @Autowired CategoriaRepository categorias;
    @Autowired UsuarioRepository usuarios;
    @Autowired PerfilRepository perfis;
    Categoria categoria;
    Usuario participante;
    Usuario organizador;

    @BeforeEach
    void preparar() {
        categoria = categorias.save(new Categoria("Pesquisa " + UUID.randomUUID()));
        participante = usuario(Perfil.PARTICIPANTE);
        organizador = usuario(Perfil.ORGANIZADOR);
    }

    @Test
    void duasTransacoesDisputamAUltimaVaga() throws Exception {
        Atividade atividade = atividadeEmOutroEvento(INICIO);
        Usuario colega = usuario(Perfil.PARTICIPANTE);
        var respostas = disputar(() -> service.inscrever(participante.getEmail(), atividade.getId()),
                                () -> service.inscrever(colega.getEmail(), atividade.getId()));
        assertThat(respostas).containsExactlyInAnyOrder("Confirmada", "As vagas desta atividade estão esgotadas.");
        assertThat(inscricoes.countByAtividadeId(atividade.getId())).isEqualTo(1);
    }

    @Test
    void mesmoParticipanteDisputaDoisHorariosSobrepostosEmEventosDiferentes() throws Exception {
        Atividade primeira = atividadeEmOutroEvento(INICIO);
        Atividade segunda = atividadeEmOutroEvento(INICIO.plusMinutes(30));
        var respostas = disputar(() -> service.inscrever(participante.getEmail(), primeira.getId()),
                                () -> service.inscrever(participante.getEmail(), segunda.getId()));
        assertThat(respostas).containsExactlyInAnyOrder("Confirmada",
            "O horário coincide com outra atividade em que você está inscrito.");
        assertThat(service.minhasInscricoes(participante.getEmail())).hasSize(1);
    }

    @Test
    void permiteAtividadesConsecutivasECancelamentoLiberaVaga() {
        Atividade primeira = atividadeEmOutroEvento(INICIO);
        Atividade seguinte = atividadeEmOutroEvento(primeira.getFim());
        service.inscrever(participante.getEmail(), primeira.getId());
        service.inscrever(participante.getEmail(), seguinte.getId());
        var registros = service.minhasInscricoes(participante.getEmail());
        assertThat(registros).hasSize(2);
        service.cancelar(participante.getEmail(), registros.getFirst().id());
        Usuario colega = usuario(Perfil.PARTICIPANTE);
        service.inscrever(colega.getEmail(), seguinte.getId());
        assertThat(inscricoes.countByAtividadeId(seguinte.getId())).isEqualTo(1);
    }

    @Test
    void cancelamentoPromoveNaOrdemERevalidaAgendaDeCadaCandidato() {
        Atividade oficina = atividadeEmOutroEvento(INICIO);
        Atividade simultanea = atividadeEmOutroEvento(INICIO.plusMinutes(30));
        Usuario primeiro = usuario(Perfil.PARTICIPANTE);
        Usuario segundo = usuario(Perfil.PARTICIPANTE);
        Usuario terceiro = usuario(Perfil.PARTICIPANTE);
        service.inscrever(participante.getEmail(), oficina.getId());
        service.entrarNaEspera(primeiro.getEmail(), oficina.getId());
        service.entrarNaEspera(segundo.getEmail(), oficina.getId());
        service.entrarNaEspera(terceiro.getEmail(), oficina.getId());
        assertThatThrownBy(() -> service.entrarNaEspera(segundo.getEmail(), oficina.getId()))
            .isInstanceOf(RegraNegocioException.class).hasMessageContaining("já está na lista");
        service.inscrever(primeiro.getEmail(), simultanea.getId());
        service.cancelar(participante.getEmail(), service.minhasInscricoes(participante.getEmail()).getFirst().id());
        assertThat(inscricoes.existsByUsuarioIdAndAtividadeId(primeiro.getId(), oficina.getId())).isFalse();
        assertThat(inscricoes.existsByUsuarioIdAndAtividadeId(segundo.getId(), oficina.getId())).isTrue();
        assertThat(service.minhasInscricoes(terceiro.getEmail())).isEmpty();
        service.cancelar(segundo.getEmail(), service.minhasInscricoes(segundo.getEmail()).getFirst().id());
        assertThat(inscricoes.existsByUsuarioIdAndAtividadeId(terceiro.getId(), oficina.getId())).isTrue();
        assertThat(inscricoes.countByAtividadeId(oficina.getId())).isOne();
    }

    private Usuario usuario(String papel) {
        Perfil perfil = perfis.findByNome(papel).orElseGet(() -> perfis.save(new Perfil(papel)));
        return usuarios.save(new Usuario("Pessoa de teste", UUID.randomUUID() + "@eventif.test",
            "hash-teste", Set.of(perfil)));
    }

    private Atividade atividadeEmOutroEvento(LocalDateTime inicio) {
        Evento evento = new Evento("Seminário", "Pesquisa e ensino", "Auditório", inicio.toLocalDate(),
            inicio.toLocalDate(), categoria, organizador);
        evento.publicar();
        eventos.save(evento);
        return atividades.save(new Atividade("Oficina", TipoAtividade.OFICINA, "Equipe", inicio,
            inicio.plusHours(1), 1, 1, evento));
    }

    private List<String> disputar(Runnable primeira, Runnable segunda) throws Exception {
        CyclicBarrier largada = new CyclicBarrier(2);
        try (ExecutorService executor = Executors.newFixedThreadPool(2)) {
            Future<String> uma = executor.submit(() -> tentar(largada, primeira));
            Future<String> outra = executor.submit(() -> tentar(largada, segunda));
            return List.of(uma.get(20, TimeUnit.SECONDS), outra.get(20, TimeUnit.SECONDS));
        }
    }

    private String tentar(CyclicBarrier largada, Runnable acao) throws Exception {
        largada.await(10, TimeUnit.SECONDS);
        try {
            acao.run();
            return "Confirmada";
        } catch (RegraNegocioException e) {
            return e.getMessage();
        }
    }
}
