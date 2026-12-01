package br.edu.ifce.eventif.service;

import br.edu.ifce.eventif.exception.RecursoNaoEncontradoException;
import br.edu.ifce.eventif.exception.RegraNegocioException;
import br.edu.ifce.eventif.form.CategoriaForm;
import br.edu.ifce.eventif.model.Categoria;
import br.edu.ifce.eventif.repository.CategoriaRepository;
import br.edu.ifce.eventif.repository.EventoRepository;
import jakarta.validation.Valid;
import java.util.List;
import java.util.Objects;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.validation.annotation.Validated;

@Service
@Validated
@Transactional(readOnly = true)
public class CategoriaService {
    private final CategoriaRepository categorias;
    private final EventoRepository eventos;

    public CategoriaService(CategoriaRepository categorias, EventoRepository eventos) {
        this.categorias = categorias;
        this.eventos = eventos;
    }

    public List<Categoria> listar() {
        return categorias.findAllByOrderByNomeAsc();
    }

    public Categoria obter(long id) {
        return categorias.findById(id).orElseThrow(() ->
            new RecursoNaoEncontradoException("Categoria não encontrada."));
    }

    @Transactional
    @PreAuthorize("hasRole('ADMIN')")
    public Categoria salvar(Long id, @Valid CategoriaForm form) {
        String nome = form.getNome().strip();
        Categoria categoria = id == null ? new Categoria(nome) : obterComBloqueio(id);
        categorias.findByNomeIgnoreCase(nome).filter(outra -> !Objects.equals(outra.getId(), id))
            .ifPresent(outra -> { throw new RegraNegocioException("Já existe uma categoria com esse nome."); });
        categoria.renomear(nome);
        try {
            return categorias.saveAndFlush(categoria);
        } catch (DataIntegrityViolationException ex) {
            throw new RegraNegocioException("Já existe uma categoria com esse nome.");
        }
    }

    @Transactional
    @PreAuthorize("hasRole('ADMIN')")
    public void excluir(long id) {
        Categoria categoria = obterComBloqueio(id);
        if (eventos.existsByCategoriaId(id)) {
            throw new RegraNegocioException("Esta categoria está em uso. Altere a categoria dos eventos antes de excluí-la.");
        }
        categorias.delete(categoria);
    }

    Categoria obterComBloqueio(long id) {
        return categorias.buscarComBloqueio(id).orElseThrow(() ->
            new RecursoNaoEncontradoException("Categoria não encontrada."));
    }
}
