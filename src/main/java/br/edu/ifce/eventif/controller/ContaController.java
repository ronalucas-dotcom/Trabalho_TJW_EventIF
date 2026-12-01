package br.edu.ifce.eventif.controller;

import br.edu.ifce.eventif.exception.RegraNegocioException;
import br.edu.ifce.eventif.form.CadastroForm;
import br.edu.ifce.eventif.service.UsuarioService;
import jakarta.validation.Valid;
import org.springframework.stereotype.Controller;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

@Controller
public class ContaController {
    private final UsuarioService usuarios;

    public ContaController(UsuarioService usuarios) {
        this.usuarios = usuarios;
    }

    @GetMapping("/login")
    public String login() {
        return "conta/login";
    }

    @GetMapping("/cadastro")
    public String cadastro(@ModelAttribute("form") CadastroForm form) {
        return "conta/cadastro";
    }

    @PostMapping("/cadastro")
    public String cadastrar(@Valid @ModelAttribute("form") CadastroForm form, BindingResult erros,
                            RedirectAttributes flash) {
        if (!erros.hasErrors()) {
            try {
                usuarios.cadastrar(form);
                flash.addFlashAttribute("sucesso", "Conta criada. Entre para se inscrever nas atividades.");
                return "redirect:/login";
            } catch (RegraNegocioException e) {
                erros.reject("cadastro.invalido", e.getMessage());
            }
        }
        return "conta/cadastro";
    }
}
