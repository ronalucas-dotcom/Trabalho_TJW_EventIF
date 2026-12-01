package br.edu.ifce.eventif.service;

import br.edu.ifce.eventif.exception.RegraNegocioException;
import br.edu.ifce.eventif.form.AtividadeForm;
import br.edu.ifce.eventif.model.*;
import br.edu.ifce.eventif.repository.AtividadeRepository;
import br.edu.ifce.eventif.repository.InscricaoRepository;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.*;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.access.AccessDeniedException;

import static org.assertj.core.api.Assertions.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class AtividadeServiceTest {
    @Mock EventoService eventos;
    @Mock AtividadeRepository atividades;
    @Mock InscricaoRepository inscricoes;
    @Mock ListaEsperaService fila;
    @InjectMocks AtividadeService service;

    private final String email = "docente@example.test";
    private final LocalDate data = LocalDate.of(2027, 5, 15);
    private final LocalDateTime inicio = data.atTime(9, 0);
    private final LocalDateTime fim = data.atTime(10, 0);
    private final Evento evento = mock(Evento.class);

    @BeforeEach
    void carregarEvento() {
        when(eventos.bloquearProprio(email, 1L)).thenReturn(evento);
    }

    private AtividadeForm formulario() {
        Atividade atividade = new Atividade("Pesquisa", TipoAtividade.OFICINA, "Docente",
            inicio, fim, 1, 5, evento);
        return AtividadeForm.de(atividade);
    }

    private void prepararPeriodo() {
        when(evento.getDataInicio()).thenReturn(data);
        when(evento.getDataFim()).thenReturn(data);
    }

    @Test
    void exigeTerminoEstritamentePosteriorAoInicio() {
        AtividadeForm form = formulario();
        form.setFim(inicio);
        assertThatThrownBy(() -> service.salvar(email, 1, null, form)).isInstanceOf(RegraNegocioException.class)
            .hasMessageContaining("posterior");
    }

    @Test
    void exigeQueAmbosOsExtremosEstejamNoEvento() {
        prepararPeriodo();
        AtividadeForm form = formulario();
        form.setFim(fim.plusDays(1));
        assertThatThrownBy(() -> service.salvar(email, 1, null, form)).isInstanceOf(RegraNegocioException.class)
            .hasMessageContaining("dentro do período");
        form.setInicio(inicio.minusDays(1));
        form.setFim(fim);
        assertThatThrownBy(() -> service.salvar(email, 1, null, form)).isInstanceOf(RegraNegocioException.class)
            .hasMessageContaining("dentro do período");
    }

    @Test
    void impedeTrocaDoIdDaAtividadeEmRotaDeEventoProprio() {
        Evento eventoDeOutraPessoa = mock(Evento.class);
        when(eventoDeOutraPessoa.getId()).thenReturn(2L);
        Atividade alheia = new Atividade("Projeto", TipoAtividade.PALESTRA, "Coordenador",
            inicio, fim, 1, 2, eventoDeOutraPessoa);
        when(atividades.buscarComBloqueio(5L)).thenReturn(Optional.of(alheia));
        assertThatThrownBy(() -> service.excluir(email, 1, 5)).isInstanceOf(AccessDeniedException.class);
        verify(atividades, never()).delete(any());
    }

    @Test
    void preservaHorarioEQuantidadeDeVagasOcupadas() {
        prepararPeriodo();
        when(evento.getId()).thenReturn(1L);
        Atividade atividade = new Atividade("Pesquisa", TipoAtividade.OFICINA, "Docente",
            inicio, fim, 1, 5, evento);
        when(atividades.buscarComBloqueio(5L)).thenReturn(Optional.of(atividade));
        when(inscricoes.countByAtividadeId(5L)).thenReturn(3L);
        AtividadeForm form = formulario();
        form.setVagas(2);
        assertThatThrownBy(() -> service.salvar(email, 1, 5L, form)).isInstanceOf(RegraNegocioException.class)
            .hasMessageContaining("total de vagas");
        form.setVagas(5);
        form.setInicio(inicio.minusMinutes(15));
        assertThatThrownBy(() -> service.salvar(email, 1, 5L, form)).isInstanceOf(RegraNegocioException.class)
            .hasMessageContaining("horário");
        verify(atividades, never()).save(any());
    }
}
