package br.edu.ifce.eventif.controller;

import br.edu.ifce.eventif.service.InscricaoService;
import br.edu.ifce.eventif.service.CertificadoPdfService;
import br.edu.ifce.eventif.service.ListaEsperaService;
import java.io.IOException;
import org.springframework.http.*;
import java.security.Principal;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

@Controller
@RequestMapping("/participante")
public class ParticipanteController {
    private final InscricaoService inscricoes;
    private final ListaEsperaService fila;
    private final CertificadoPdfService pdf;

    public ParticipanteController(InscricaoService inscricoes, ListaEsperaService fila, CertificadoPdfService pdf) {
        this.inscricoes = inscricoes;
        this.fila = fila;
        this.pdf = pdf;
    }

    @GetMapping("/inscricoes")
    public String listar(Principal usuario, Model model) {
        model.addAttribute("inscricoes", inscricoes.minhasInscricoes(usuario.getName()));
        model.addAttribute("esperas", fila.minhas(usuario.getName()));
        return "participante/inscricoes";
    }

    @PostMapping("/atividades/{id}/inscrever")
    public String inscrever(@PathVariable long id, Principal usuario, RedirectAttributes flash) {
        return RespostaAcao.executar(() -> inscricoes.inscrever(usuario.getName(), id),
                flash, "Inscrição confirmada.", "/participante/inscricoes");
    }

    @PostMapping("/inscricoes/{id}/cancelar")
    public String cancelar(@PathVariable long id, Principal usuario, RedirectAttributes flash) {
        return RespostaAcao.executar(() -> inscricoes.cancelar(usuario.getName(), id),
                flash, "Inscrição cancelada.", "/participante/inscricoes");
    }

    @PostMapping("/atividades/{id}/espera")
    public String aguardar(@PathVariable long id, Principal usuario, RedirectAttributes flash) {
        return RespostaAcao.executar(() -> inscricoes.entrarNaEspera(usuario.getName(), id),
            flash, "Você entrou na lista de espera.", "/participante/inscricoes");
    }

    @PostMapping("/atividades/{id}/espera/sair")
    public String sairDaEspera(@PathVariable long id, Principal usuario, RedirectAttributes flash) {
        return RespostaAcao.executar(() -> inscricoes.sairDaEspera(usuario.getName(), id),
            flash, "Você saiu da lista de espera.", "/participante/inscricoes");
    }

    @GetMapping(value = "/eventos/{id}/certificado.pdf", produces = MediaType.APPLICATION_PDF_VALUE)
    public ResponseEntity<byte[]> baixarCertificado(@PathVariable long id, Principal usuario) throws IOException {
        return ResponseEntity.ok().contentType(MediaType.APPLICATION_PDF)
            .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=\"certificado-eventif-" + id + ".pdf\"")
            .cacheControl(CacheControl.noStore()).body(pdf.emitir(usuario.getName(), id));
    }

    @GetMapping("/eventos/{id}/certificado")
    public String certificado(@PathVariable long id, Principal usuario, Model model) {
        model.addAttribute("certificado", inscricoes.certificado(usuario.getName(), id));
        model.addAttribute("eventoId", id);
        return "participante/certificado";
    }
}
