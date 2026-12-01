package br.edu.ifce.eventif.controller;

import br.edu.ifce.eventif.exception.RegraNegocioException;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

final class RespostaAcao {
    private RespostaAcao() {}

    static String executar(Runnable operacao, RedirectAttributes flash, String mensagem, String destino) {
        try {
            operacao.run();
            flash.addFlashAttribute("sucesso", mensagem);
        } catch (RegraNegocioException e) {
            flash.addFlashAttribute("erro", e.getMessage());
        }
        return "redirect:" + destino;
    }
}
