package br.edu.ifce.eventif.service;

import br.edu.ifce.eventif.exception.RecursoNaoEncontradoException;
import br.edu.ifce.eventif.exception.RegraNegocioException;
import br.edu.ifce.eventif.form.EventoForm;
import br.edu.ifce.eventif.model.*;
import br.edu.ifce.eventif.repository.*;
import jakarta.validation.Valid;
import java.util.List;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.validation.annotation.Validated;

@Service
@Validated
@Transactional(readOnly = true)
public class EventoService {
    private static final int EVENTOS_POR_PAGINA = 6;
    private final EventoRepository eventos;
    private final CategoriaService categorias;
    private final UsuarioRepository usuarios;
    private final AtividadeRepository atividades;
    private final InscricaoRepository inscricoes;

    public EventoService(EventoRepository eventos, CategoriaService categorias, UsuarioRepository usuarios,
                         AtividadeRepository atividades, InscricaoRepository inscricoes) {
        this.eventos = eventos;
        this.categorias = categorias;
        this.usuarios = usuarios;
        this.atividades = atividades;
        this.inscricoes = inscricoes;
    }

    public Page<Evento> publicados(Long categoriaId, int pagina) {
        int numero = Math.clamp(pagina, 0, Integer.MAX_VALUE / EVENTOS_POR_PAGINA);
        PageRequest pedido = PageRequest.of(numero, EVENTOS_POR_PAGINA, Sort.by("dataInicio", "id"));
        return categoriaId == null ? eventos.findByStatus(StatusEvento.PUBLICADO, pedido)
            : eventos.findByStatusAndCategoriaId(StatusEvento.PUBLICADO, categoriaId, pedido);
    }

    public Evento publicado(long id) {
        return eventos.findByIdAndStatus(id, StatusEvento.PUBLICADO)
            .orElseThrow(() -> new RecursoNaoEncontradoException("Evento publicado não encontrado."));
    }

    public List<Evento> meus(String email) {
        organizadorAtual(email);
        return eventos.findByOrganizadorEmailIgnoreCaseOrderByDataInicioDescIdDesc(email);
    }

    public Evento proprio(String email, long id) {
        Evento evento = eventos.findOneById(id).orElseThrow(EventoService::naoEncontrado);
        conferirResponsavel(evento, email);
        return evento;
    }

    Evento bloquearProprio(String email, long id) {
        Evento evento = eventos.buscarComBloqueio(id).orElseThrow(EventoService::naoEncontrado);
        conferirResponsavel(evento, email);
        return evento;
    }

    private static RecursoNaoEncontradoException naoEncontrado() {
        return new RecursoNaoEncontradoException("Evento não encontrado.");
    }

    private void conferirResponsavel(Evento evento, String email) {
        Usuario responsavel = evento.getOrganizador();
        if (!responsavel.getEmail().equalsIgnoreCase(email)) {
            throw new AccessDeniedException("Apenas o organizador responsável tem acesso a este evento.");
        }
        conferirPerfil(responsavel);
    }

    private Usuario organizadorAtual(String email) {
        Usuario usuario = usuarios.findByEmailIgnoreCase(email)
            .orElseThrow(() -> new AccessDeniedException("Organizador não encontrado."));
        conferirPerfil(usuario);
        return usuario;
    }

    private void conferirPerfil(Usuario usuario) {
        if (!usuario.isAtivo() || !usuario.temPerfil(Perfil.ORGANIZADOR)) {
            throw new AccessDeniedException("Sua conta não possui acesso de organizador.");
        }
    }

    void conferirEditavel(Evento evento) {
        if (evento.getStatus() == StatusEvento.ENCERRADO) {
            throw new RegraNegocioException("O evento foi encerrado. Seus registros estão preservados para certificação.");
        }
    }

    @Transactional
    public Evento salvar(String email, Long id, @Valid EventoForm form) {
        Evento evento = id == null ? null : bloquearProprio(email, id);
        if (evento != null) {
            conferirEditavel(evento);
        }
        if (form.getDataFim().isBefore(form.getDataInicio())) {
            throw new RegraNegocioException("A data final do evento deve ser igual ou posterior à inicial.");
        }
        if (id != null && atividades.existeForaDoPeriodo(id, form.getDataInicio(), form.getDataFim())) {
            throw new RegraNegocioException("O novo período deixaria atividades fora das datas do evento.");
        }
        Categoria categoria = categorias.obterComBloqueio(form.getCategoriaId());
        if (evento == null) {
            Usuario organizador = organizadorAtual(email);
            evento = new Evento(form.getTitulo(), form.getDescricao(), form.getLocal(), form.getDataInicio(),
                form.getDataFim(), categoria, organizador);
        } else {
            evento.atualizar(form.getTitulo(), form.getDescricao(), form.getLocal(), form.getDataInicio(),
                form.getDataFim(), categoria);
        }
        return eventos.save(evento);
    }

    @Transactional
    public void publicar(String email, long id) {
        Evento evento = bloquearProprio(email, id);
        if (evento.getStatus() != StatusEvento.RASCUNHO) {
            throw new RegraNegocioException("Apenas eventos em rascunho podem ser publicados.");
        }
        evento.publicar();
    }

    @Transactional
    public void encerrar(String email, long id) {
        Evento evento = bloquearProprio(email, id);
        if (evento.getStatus() != StatusEvento.PUBLICADO) {
            throw new RegraNegocioException("Apenas eventos publicados podem ser encerrados.");
        }
        evento.encerrar();
    }

    @Transactional
    public void excluir(String email, long id) {
        Evento evento = bloquearProprio(email, id);
        if (inscricoes.existsByAtividadeEventoId(id)) {
            throw new RegraNegocioException("Há inscrições neste evento. Sua exclusão apagaria o histórico de participação.");
        }
        eventos.delete(evento);
    }
}
