package br.edu.ifce.eventif.service;

import br.edu.ifce.eventif.exception.RegraNegocioException;
import br.edu.ifce.eventif.model.*;
import br.edu.ifce.eventif.repository.*;
import java.time.*;
import java.util.*;
import org.junit.jupiter.api.*;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.*;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.test.util.ReflectionTestUtils;
import static org.assertj.core.api.Assertions.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class InscricaoServiceTest {
    private static final Clock RELOGIO = Clock.fixed(Instant.parse("2026-05-11T10:00:00Z"), ZoneOffset.UTC);
    private static final LocalDateTime AGORA = LocalDateTime.now(RELOGIO);
    @Mock InscricaoRepository inscricoes;
    @Mock AtividadeRepository atividades;
    @Mock EventoRepository eventos;
    @Mock UsuarioRepository usuarios;
    @Mock ListaEsperaService fila;
    InscricaoService service;
    Usuario aluna;
    Usuario organizador;
    Evento evento;
    Atividade atividade;

    @BeforeEach
    void preparar() {
        service = new InscricaoService(inscricoes, atividades, eventos, usuarios, RELOGIO, fila);
        aluna = usuario(1L, "ana@eventif.test", Perfil.PARTICIPANTE);
        organizador = usuario(2L, "rui@eventif.test", Perfil.ORGANIZADOR);
        evento = new Evento("Semana", "Encontros", "Campus", AGORA.toLocalDate(),
            AGORA.plusDays(1).toLocalDate(), new Categoria("Ciências"), organizador);
        ReflectionTestUtils.setField(evento, "id", 8L);
        atividade = new Atividade("Robótica", TipoAtividade.OFICINA, "Rui", AGORA.plusHours(1),
            AGORA.plusHours(3), 2, 1, evento);
        ReflectionTestUtils.setField(atividade, "id", 9L);
    }

    @Test
    void recusaInscricaoEmRascunho() {
        simularInscricao();
        assertThatThrownBy(() -> service.inscrever(aluna.getEmail(), 9L))
            .isInstanceOf(RegraNegocioException.class).hasMessageContaining("publicado");
        verify(inscricoes, never()).save(any());
    }

    @Test
    void recusaDuplicata() {
        evento.publicar();
        simularInscricao();
        when(inscricoes.existsByUsuarioIdAndAtividadeId(1L, 9L)).thenReturn(true);
        assertThatThrownBy(() -> service.inscrever(aluna.getEmail(), 9L))
            .isInstanceOf(RegraNegocioException.class).hasMessageContaining("já está inscrito");
        verify(inscricoes, never()).save(any());
    }

    @Test
    void recusaAtividadeLotada() {
        evento.publicar();
        simularInscricao();
        when(inscricoes.countByAtividadeId(9L)).thenReturn(1L);
        assertThatThrownBy(() -> service.inscrever(aluna.getEmail(), 9L))
            .isInstanceOf(RegraNegocioException.class).hasMessageContaining("esgotadas");
        verify(inscricoes, never()).save(any());
    }

    @Test
    void recusaCancelamentoNoInstanteDeInicio() {
        ReflectionTestUtils.setField(atividade, "inicio", AGORA);
        simularCancelamento(aluna);
        assertThatThrownBy(() -> service.cancelar(aluna.getEmail(), 17L))
            .isInstanceOf(RegraNegocioException.class).hasMessageContaining("antes do início");
        verify(inscricoes, never()).delete(any());
    }

    @Test
    void recusaCancelamentoDeOutraPessoa() {
        simularCancelamento(usuario(4L, "leo@eventif.test", Perfil.PARTICIPANTE));
        assertThatThrownBy(() -> service.cancelar(aluna.getEmail(), 17L)).isInstanceOf(AccessDeniedException.class);
        verify(inscricoes, never()).delete(any());
    }

    @Test
    void exigeEncerramentoParaCertificado() {
        evento.publicar();
        simularCertificado();
        assertThatThrownBy(() -> service.certificado(aluna.getEmail(), 8L))
            .isInstanceOf(RegraNegocioException.class).hasMessageContaining("encerramento");
    }

    @Test
    void exigePresencaParaCertificado() {
        evento.encerrar();
        simularCertificado();
        assertThatThrownBy(() -> service.certificado(aluna.getEmail(), 8L))
            .isInstanceOf(RegraNegocioException.class).hasMessageContaining("presença");
    }

    @Test
    void emiteCertificadoComAHoraTotalApurada() {
        evento.encerrar();
        simularCertificado();
        when(inscricoes.somarHorasPresentes(1L, 8L)).thenReturn(7L);
        assertThat(service.certificado(aluna.getEmail(), 8L)).isEqualTo(new Certificado(aluna.getNome(), "Semana", 7));
    }

    @Test
    void naoAlteraPresencaComSelecaoDeOutraTurma() {
        evento.publicar();
        simularBloqueioAtividade();
        when(usuarios.findByEmailIgnoreCase(organizador.getEmail())).thenReturn(Optional.of(organizador));
        Inscricao existente = new Inscricao(aluna, atividade, AGORA);
        ReflectionTestUtils.setField(existente, "id", 20L);
        existente.registrarPresenca(true);
        when(inscricoes.findByAtividadeIdOrderByUsuarioNomeAscIdAsc(9L)).thenReturn(List.of(existente));
        assertThatThrownBy(() -> service.registrarPresenca(organizador.getEmail(), 8L, 9L, Set.of(42L)))
            .isInstanceOf(AccessDeniedException.class);
        assertThat(existente.isPresente()).isTrue();
    }

    @Test
    void preservaPresencasConsolidadas() {
        evento.encerrar();
        simularBloqueioAtividade();
        when(usuarios.findByEmailIgnoreCase(organizador.getEmail())).thenReturn(Optional.of(organizador));
        assertThatThrownBy(() -> service.registrarPresenca(organizador.getEmail(), 8L, 9L, Set.of()))
            .isInstanceOf(RegraNegocioException.class).hasMessageContaining("consolidadas");
    }

    private void simularBloqueioAtividade() {
        when(atividades.buscarEventoId(9L)).thenReturn(Optional.of(8L));
        when(eventos.buscarComBloqueio(8L)).thenReturn(Optional.of(evento));
        when(atividades.buscarComBloqueio(9L)).thenReturn(Optional.of(atividade));
    }

    private void simularInscricao() {
        simularBloqueioAtividade();
        when(usuarios.bloquearPorEmail(aluna.getEmail())).thenReturn(Optional.of(aluna));
    }

    private void simularCancelamento(Usuario dono) {
        simularBloqueioAtividade();
        when(usuarios.findByEmailIgnoreCase(aluna.getEmail())).thenReturn(Optional.of(aluna));
        when(inscricoes.buscarAtividadeId(17L)).thenReturn(Optional.of(9L));
        when(inscricoes.findById(17L)).thenReturn(Optional.of(new Inscricao(dono, atividade, AGORA)));
    }

    private void simularCertificado() {
        when(usuarios.findByEmailIgnoreCase(aluna.getEmail())).thenReturn(Optional.of(aluna));
        when(eventos.findById(8L)).thenReturn(Optional.of(evento));
    }

    private static Usuario usuario(Long id, String email, String perfil) {
        Usuario usuario = new Usuario("Pessoa " + id, email, "hash-teste", Set.of(new Perfil(perfil)));
        ReflectionTestUtils.setField(usuario, "id", id);
        return usuario;
    }
}
