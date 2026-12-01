package br.edu.ifce.eventif.controller;

import br.edu.ifce.eventif.exception.RegraNegocioException;
import br.edu.ifce.eventif.form.EventoForm;
import br.edu.ifce.eventif.service.CategoriaService;
import br.edu.ifce.eventif.service.EventoService;
import jakarta.validation.Valid;
import java.security.Principal;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

@Controller
@RequestMapping("/organizador/eventos")
public class OrganizadorEventoController {
    private final EventoService eventos;
    private final CategoriaService categorias;

    public OrganizadorEventoController(EventoService eventos, CategoriaService categorias) {
        this.eventos = eventos;
        this.categorias = categorias;
    }

    @GetMapping
    public String listar(Principal usuario, Model model) {
        model.addAttribute("eventos", eventos.meus(usuario.getName()));
        return "organizador/eventos";
    }

    @GetMapping("/novo")
    public String novo(Model model) {
        model.addAttribute("form", new EventoForm());
        return formulario(model, null);
    }

    @GetMapping("/{id}/editar")
    public String editar(@PathVariable long id, Principal usuario, Model model) {
        model.addAttribute("form", EventoForm.de(eventos.proprio(usuario.getName(), id)));
        return formulario(model, id);
    }

    @PostMapping({"", "/{id}"})
    public String salvar(@PathVariable(required = false) Long id, @Valid @ModelAttribute("form") EventoForm form,
                         BindingResult erros, Principal usuario, Model model, RedirectAttributes flash) {
        if (erros.hasErrors()) {
            if (id != null) eventos.proprio(usuario.getName(), id);
            return formulario(model, id);
        }
        try {
            eventos.salvar(usuario.getName(), id, form);
        } catch (RegraNegocioException e) {
            erros.reject("evento.invalido", e.getMessage());
            return formulario(model, id);
        }
        flash.addFlashAttribute("sucesso", "Evento salvo.");
        return "redirect:/organizador/eventos";
    }

    private String formulario(Model model, Long id) {
        model.addAttribute("eventoId", id);
        model.addAttribute("categorias", categorias.listar());
        return "organizador/form-evento";
    }

    @PostMapping("/{id}/publicar")
    public String publicar(@PathVariable long id, Principal usuario, RedirectAttributes flash) {
        return RespostaAcao.executar(() -> eventos.publicar(usuario.getName(), id),
                flash, "Evento publicado na agenda.", "/organizador/eventos");
    }

    @PostMapping("/{id}/encerrar")
    public String encerrar(@PathVariable long id, Principal usuario, RedirectAttributes flash) {
        return RespostaAcao.executar(() -> eventos.encerrar(usuario.getName(), id),
                flash, "Evento encerrado.", "/organizador/eventos");
    }

    @PostMapping("/{id}/excluir")
    public String excluir(@PathVariable long id, Principal usuario, RedirectAttributes flash) {
        return RespostaAcao.executar(() -> eventos.excluir(usuario.getName(), id),
                flash, "Evento excluído.", "/organizador/eventos");
    }
}
