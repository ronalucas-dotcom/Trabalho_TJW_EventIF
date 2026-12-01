package br.edu.ifce.eventif.service;

import br.edu.ifce.eventif.exception.RegraNegocioException;
import br.edu.ifce.eventif.form.EventoForm;
import br.edu.ifce.eventif.model.*;
import br.edu.ifce.eventif.repository.*;
import java.time.LocalDate;
import java.util.Optional;
import java.util.Set;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.*;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.access.AccessDeniedException;

import static org.assertj.core.api.Assertions.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class EventoServiceTest {
    @Mock EventoRepository eventos;
    @Mock CategoriaService categorias;
    @Mock UsuarioRepository usuarios;
    @Mock AtividadeRepository atividades;
    @Mock InscricaoRepository inscricoes;
    @InjectMocks EventoService service;

    private final String email = "docente@example.test";
    private final LocalDate data = LocalDate.of(2027, 5, 15);
    private final Categoria categoria = new Categoria("Tecnologia");
    private final Usuario organizador = new Usuario("Docente", email, "hash", Set.of(new Perfil(Perfil.ORGANIZADOR)));
    private final Evento evento = new Evento("Congresso", "Programação acadêmica", "Campus",
        data, data, categoria, organizador);

    private EventoForm form() {
        EventoForm form = new EventoForm();
        form.setTitulo("Congresso");
        form.setDescricao("Programação acadêmica");
        form.setLocal("Campus");
        form.setCategoriaId(1L);
        form.setDataInicio(data);
        form.setDataFim(data);
        return form;
    }

    @Test
    void eventoDeUmDiaNasceComoRascunhoComOrganizadorDaSessao() {
        when(categorias.obterComBloqueio(1)).thenReturn(categoria);
        when(usuarios.findByEmailIgnoreCase(email)).thenReturn(Optional.of(organizador));
        when(eventos.save(any())).thenAnswer(chamada -> chamada.getArgument(0));
        Evento criado = service.salvar(email, null, form());
        assertThat(criado.getStatus()).isEqualTo(StatusEvento.RASCUNHO);
        assertThat(criado.getOrganizador()).isSameAs(organizador);
    }

    @Test
    void impedeFimDoEventoAnteriorAoInicio() {
        EventoForm form = form();
        form.setDataFim(data.minusDays(1));
        assertThatThrownBy(() -> service.salvar(email, null, form)).isInstanceOf(RegraNegocioException.class)
            .hasMessageContaining("data final");
        verify(eventos, never()).save(any());
    }

    @Test
    void impedeReducaoDoPeriodoQueExcluaAtividadesExistentes() {
        when(eventos.buscarComBloqueio(7L)).thenReturn(Optional.of(evento));
        when(atividades.existeForaDoPeriodo(7, data, data)).thenReturn(true);
        assertThatThrownBy(() -> service.salvar(email, 7L, form())).isInstanceOf(RegraNegocioException.class)
            .hasMessageContaining("atividades fora");
    }

    @Test
    void outroOrganizadorNaoPodeAlterarEventoPeloId() {
        when(eventos.buscarComBloqueio(7L)).thenReturn(Optional.of(evento));
        String outro = "colega@example.test";
        assertThatThrownBy(() -> service.salvar(outro, 7L, form())).isInstanceOf(AccessDeniedException.class);
        assertThatThrownBy(() -> service.publicar(outro, 7)).isInstanceOf(AccessDeniedException.class);
        assertThatThrownBy(() -> service.encerrar(outro, 7)).isInstanceOf(AccessDeniedException.class);
        assertThatThrownBy(() -> service.excluir(outro, 7)).isInstanceOf(AccessDeniedException.class);
        assertThat(evento.getStatus()).isEqualTo(StatusEvento.RASCUNHO);
    }

    @Test
    void retiradaDoPerfilImpedeNovaEdicaoDoProprioEvento() {
        when(eventos.buscarComBloqueio(7L)).thenReturn(Optional.of(evento));
        organizador.retirarPerfil(Perfil.ORGANIZADOR);
        assertThatThrownBy(() -> service.publicar(email, 7)).isInstanceOf(AccessDeniedException.class);
        assertThat(evento.getStatus()).isEqualTo(StatusEvento.RASCUNHO);
    }

    @Test
    void publicadaEEncerradaEmSequenciaSemReabrir() {
        when(eventos.buscarComBloqueio(7L)).thenReturn(Optional.of(evento));
        assertThatThrownBy(() -> service.encerrar(email, 7)).isInstanceOf(RegraNegocioException.class);
        service.publicar(email, 7);
        assertThat(evento.getStatus()).isEqualTo(StatusEvento.PUBLICADO);
        service.encerrar(email, 7);
        assertThat(evento.getStatus()).isEqualTo(StatusEvento.ENCERRADO);
        assertThatThrownBy(() -> service.publicar(email, 7)).isInstanceOf(RegraNegocioException.class);
    }

    @Test
    void protegeHistoricoNaExclusao() {
        when(eventos.buscarComBloqueio(7L)).thenReturn(Optional.of(evento));
        when(inscricoes.existsByAtividadeEventoId(7L)).thenReturn(true);
        assertThatThrownBy(() -> service.excluir(email, 7)).isInstanceOf(RegraNegocioException.class);
        verify(eventos, never()).delete(any());
    }
}
