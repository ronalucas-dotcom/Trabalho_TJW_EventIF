package br.edu.ifce.eventif.service;

import br.edu.ifce.eventif.dto.AtividadeDisponivel;
import br.edu.ifce.eventif.exception.RecursoNaoEncontradoException;
import br.edu.ifce.eventif.exception.RegraNegocioException;
import br.edu.ifce.eventif.form.AtividadeForm;
import br.edu.ifce.eventif.model.Atividade;
import br.edu.ifce.eventif.model.Evento;
import br.edu.ifce.eventif.model.StatusEvento;
import br.edu.ifce.eventif.repository.AtividadeRepository;
import br.edu.ifce.eventif.repository.InscricaoRepository;
import jakarta.validation.Valid;
import java.util.List;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.validation.annotation.Validated;

@Service
@Validated
@Transactional(readOnly = true)
public class AtividadeService {
    private final EventoService eventos;
    private final AtividadeRepository atividades;
    private final InscricaoRepository inscricoes;
    private final ListaEsperaService fila;

    public AtividadeService(EventoService eventos, AtividadeRepository atividades, InscricaoRepository inscricoes,
                            ListaEsperaService fila) {
        this.eventos = eventos;
        this.atividades = atividades;
        this.inscricoes = inscricoes;
        this.fila = fila;
    }

    public List<Atividade> listar(String email, long eventoId) {
        eventos.proprio(email, eventoId);
        return atividades.findByEventoIdOrderByInicioAscIdAsc(eventoId);
    }

    public List<AtividadeDisponivel> publica(long eventoId) {
        eventos.publicado(eventoId);
        return atividades.consultarDisponiveis(eventoId, StatusEvento.PUBLICADO);
    }

    public Atividade propria(String email, long eventoId, long id) {
        eventos.proprio(email, eventoId);
        Atividade atividade = atividades.findById(id).orElseThrow(AtividadeService::naoEncontrada);
        conferirEvento(atividade, eventoId);
        return atividade;
    }

    private Atividade bloquear(long eventoId, long id) {
        Atividade atividade = atividades.buscarComBloqueio(id).orElseThrow(AtividadeService::naoEncontrada);
        conferirEvento(atividade, eventoId);
        return atividade;
    }

    private static void conferirEvento(Atividade atividade, long eventoId) {
        if (atividade.getEvento().getId() != eventoId) {
            throw new AccessDeniedException("A atividade não pertence a este evento.");
        }
    }

    private static RecursoNaoEncontradoException naoEncontrada() {
        return new RecursoNaoEncontradoException("Atividade não encontrada.");
    }

    @Transactional
    public Atividade salvar(String email, long eventoId, Long id, @Valid AtividadeForm form) {
        Evento evento = eventos.bloquearProprio(email, eventoId);
        Atividade atividade = id == null ? null : bloquear(eventoId, id);
        eventos.conferirEditavel(evento);
        if (!form.getFim().isAfter(form.getInicio())) {
            throw new RegraNegocioException("O término da atividade deve ser posterior ao início.");
        }
        if (form.getInicio().toLocalDate().isBefore(evento.getDataInicio())
            || form.getFim().toLocalDate().isAfter(evento.getDataFim())) {
            throw new RegraNegocioException("A atividade deve começar e terminar dentro do período do evento.");
        }
        if (atividade == null) {
            atividade = new Atividade(form.getTitulo(), form.getTipo(), form.getMinistrante(), form.getInicio(),
                form.getFim(), form.getCargaHoraria(), form.getVagas(), evento);
        } else {
            long ocupadas = inscricoes.countByAtividadeId(id);
            if (form.getVagas() < ocupadas) {
                throw new RegraNegocioException("O total de vagas não pode ser menor que o número de inscritos.");
            }
            if (ocupadas > 0 && (!atividade.getInicio().equals(form.getInicio()) || !atividade.getFim().equals(form.getFim()))) {
                throw new RegraNegocioException("O horário de uma atividade com inscrições não pode ser alterado.");
            }
            int vagasAnteriores = atividade.getVagas();
            atividade.atualizar(form.getTitulo(), form.getTipo(), form.getMinistrante(), form.getInicio(),
                form.getFim(), form.getCargaHoraria(), form.getVagas());
            if (atividade.getVagas() > vagasAnteriores) fila.preencherVagas(atividade);
        }
        return atividades.save(atividade);
    }

    @Transactional
    public void excluir(String email, long eventoId, long id) {
        Evento evento = eventos.bloquearProprio(email, eventoId);
        Atividade atividade = bloquear(eventoId, id);
        eventos.conferirEditavel(evento);
        if (inscricoes.existsByAtividadeId(id)) {
            throw new RegraNegocioException("Não é possível excluir uma atividade com inscrições.");
        }
        atividades.delete(atividade);
    }
}
