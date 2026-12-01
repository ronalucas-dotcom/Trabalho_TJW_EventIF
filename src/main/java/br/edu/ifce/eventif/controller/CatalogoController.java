package br.edu.ifce.eventif.controller;

import br.edu.ifce.eventif.service.AtividadeService;
import br.edu.ifce.eventif.service.CategoriaService;
import br.edu.ifce.eventif.service.EventoService;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;

@Controller
public class CatalogoController {
    private final EventoService eventos;
    private final AtividadeService atividades;
    private final CategoriaService categorias;

    public CatalogoController(EventoService eventos, AtividadeService atividades, CategoriaService categorias) {
        this.eventos = eventos;
        this.atividades = atividades;
        this.categorias = categorias;
    }

    @GetMapping("/")
    public String agenda(@RequestParam(required = false) Long categoria,
                        @RequestParam(defaultValue = "0") int pagina, Model model) {
        model.addAttribute("eventos", eventos.publicados(categoria, pagina));
        model.addAttribute("categorias", categorias.listar());
        model.addAttribute("categoriaSelecionada", categoria);
        return "catalogo/agenda";
    }

    @GetMapping("/eventos/{id}")
    public String detalhes(@PathVariable long id, Model model) {
        model.addAttribute("evento", eventos.publicado(id));
        model.addAttribute("programacao", atividades.publica(id));
        return "catalogo/evento";
    }
}
