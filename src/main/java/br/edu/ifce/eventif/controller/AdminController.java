package br.edu.ifce.eventif.controller;

import br.edu.ifce.eventif.exception.RegraNegocioException;
import br.edu.ifce.eventif.form.CategoriaForm;
import br.edu.ifce.eventif.service.CategoriaService;
import br.edu.ifce.eventif.service.UsuarioService;
import jakarta.validation.Valid;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

@Controller
@RequestMapping("/admin")
public class AdminController {
    private final CategoriaService categorias;
    private final UsuarioService usuarios;

    public AdminController(CategoriaService categorias, UsuarioService usuarios) {
        this.categorias = categorias;
        this.usuarios = usuarios;
    }

    @GetMapping("/categorias")
    public String categorias(Model model) {
        model.addAttribute("form", new CategoriaForm());
        return paginaCategorias(model, null);
    }

    @GetMapping("/categorias/{id}/editar")
    public String editarCategoria(@PathVariable long id, Model model) {
        model.addAttribute("form", CategoriaForm.de(categorias.obter(id)));
        return paginaCategorias(model, id);
    }

    @PostMapping({"/categorias", "/categorias/{id}"})
    public String salvarCategoria(@PathVariable(required = false) Long id,
            @Valid @ModelAttribute("form") CategoriaForm form, BindingResult erros, Model model,
            RedirectAttributes flash) {
        if (!erros.hasErrors()) {
            try {
                categorias.salvar(id, form);
                flash.addFlashAttribute("sucesso", "Categoria salva.");
                return "redirect:/admin/categorias";
            } catch (RegraNegocioException e) {
                erros.reject("categoria.invalida", e.getMessage());
            }
        }
        return paginaCategorias(model, id);
    }

    private String paginaCategorias(Model model, Long id) {
        model.addAttribute("categorias", categorias.listar());
        model.addAttribute("categoriaId", id);
        return "admin/categorias";
    }

    @PostMapping("/categorias/{id}/excluir")
    public String excluirCategoria(@PathVariable long id, RedirectAttributes flash) {
        return RespostaAcao.executar(() -> categorias.excluir(id), flash, "Categoria excluída.", "/admin/categorias");
    }

    @GetMapping("/usuarios")
    public String usuarios(Model model) {
        model.addAttribute("usuarios", usuarios.listarUsuarios());
        return "admin/usuarios";
    }

    @PostMapping("/usuarios/{id}/organizador")
    public String perfil(@PathVariable long id, @RequestParam boolean conceder, RedirectAttributes flash) {
        return RespostaAcao.executar(() -> usuarios.definirOrganizador(id, conceder), flash,
                "Perfil de organizador atualizado.", "/admin/usuarios");
    }
}
