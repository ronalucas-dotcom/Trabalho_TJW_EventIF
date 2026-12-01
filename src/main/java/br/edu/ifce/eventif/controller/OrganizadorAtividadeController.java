package br.edu.ifce.eventif.controller;

import br.edu.ifce.eventif.exception.RegraNegocioException;
import br.edu.ifce.eventif.form.AtividadeForm;
import br.edu.ifce.eventif.model.TipoAtividade;
import br.edu.ifce.eventif.service.AtividadeService;
import br.edu.ifce.eventif.service.EventoService;
import br.edu.ifce.eventif.service.InscricaoService;
import jakarta.validation.Valid;
import java.security.Principal;
import java.util.Set;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

@Controller
@RequestMapping("/organizador/eventos/{eventoId}/atividades")
public class OrganizadorAtividadeController {
    private final EventoService eventos;
    private final AtividadeService atividades;
    private final InscricaoService inscricoes;

    public OrganizadorAtividadeController(EventoService eventos, AtividadeService atividades, InscricaoService inscricoes) {
        this.eventos = eventos;
        this.atividades = atividades;
        this.inscricoes = inscricoes;
    }

    @GetMapping
    public String listar(@PathVariable long eventoId, Principal usuario, Model model) {
        model.addAttribute("evento", eventos.proprio(usuario.getName(), eventoId));
        model.addAttribute("atividades", atividades.listar(usuario.getName(), eventoId));
        return "organizador/atividades";
    }

    @GetMapping("/nova")
    public String nova(@PathVariable long eventoId, Principal usuario, Model model) {
        model.addAttribute("form", new AtividadeForm());
        return formulario(usuario, eventoId, null, model);
    }

    @GetMapping("/{id}/editar")
    public String editar(@PathVariable long eventoId, @PathVariable long id, Principal usuario, Model model) {
        model.addAttribute("form", AtividadeForm.de(atividades.propria(usuario.getName(), eventoId, id)));
        return formulario(usuario, eventoId, id, model);
    }

    @PostMapping({"", "/{id}"})
    public String salvar(@PathVariable long eventoId, @PathVariable(required = false) Long id,
                         @Valid @ModelAttribute("form") AtividadeForm form, BindingResult erros,
                         Principal usuario, Model model, RedirectAttributes flash) {
        if (erros.hasErrors()) {
            if (id != null) atividades.propria(usuario.getName(), eventoId, id);
            return formulario(usuario, eventoId, id, model);
        }
        try {
            atividades.salvar(usuario.getName(), eventoId, id, form);
        } catch (RegraNegocioException e) {
            erros.reject("atividade.invalida", e.getMessage());
            return formulario(usuario, eventoId, id, model);
        }
        flash.addFlashAttribute("sucesso", "Atividade salva.");
        return "redirect:" + caminho(eventoId);
    }

    private String formulario(Principal usuario, long eventoId, Long id, Model model) {
        model.addAttribute("evento", eventos.proprio(usuario.getName(), eventoId));
        model.addAttribute("atividadeId", id);
        model.addAttribute("tipos", TipoAtividade.values());
        return "organizador/form-atividade";
    }

    @PostMapping("/{id}/excluir")
    public String excluir(@PathVariable long eventoId, @PathVariable long id, Principal usuario, RedirectAttributes flash) {
        return RespostaAcao.executar(() -> atividades.excluir(usuario.getName(), eventoId, id),
                flash, "Atividade excluída.", caminho(eventoId));
    }

    @GetMapping("/{id}/inscritos")
    public String inscritos(@PathVariable long eventoId, @PathVariable long id, Principal usuario, Model model) {
        model.addAttribute("evento", eventos.proprio(usuario.getName(), eventoId));
        model.addAttribute("atividade", atividades.propria(usuario.getName(), eventoId, id));
        model.addAttribute("inscritos", inscricoes.listarInscritos(usuario.getName(), eventoId, id));
        return "organizador/inscritos";
    }

    @PostMapping("/{id}/presenca")
    public String presenca(@PathVariable long eventoId, @PathVariable long id,
                           @RequestParam(required = false, defaultValue = "") Set<Long> presentes,
                           Principal usuario, RedirectAttributes flash) {
        return RespostaAcao.executar(() -> inscricoes.registrarPresenca(usuario.getName(), eventoId, id, presentes),
                flash, "Lista de presença salva.", caminho(eventoId) + "/" + id + "/inscritos");
    }

    private String caminho(long eventoId) {
        return "/organizador/eventos/" + eventoId + "/atividades";
    }
}
