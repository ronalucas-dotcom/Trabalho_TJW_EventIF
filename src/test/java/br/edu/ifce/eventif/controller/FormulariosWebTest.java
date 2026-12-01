package br.edu.ifce.eventif.controller;

import br.edu.ifce.eventif.repository.EventoRepository;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.not;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class FormulariosWebTest {
    private static final String ORGANIZADOR = "organizador@eventif.test";
    private static final String SEGUNDO_ORGANIZADOR = "organizador2@eventif.test";

    @Autowired MockMvc mvc;
    @Autowired EventoRepository eventos;

    @Test
    void cadastroReexibeOsErrosSemReexporASenha() throws Exception {
        mvc.perform(post("/cadastro").with(csrf()).param("nome", "")
                        .param("email", "abc").param("senha", "senhaCegaDeTeste"))
                .andExpect(status().isOk())
                .andExpect(model().attributeHasFieldErrors("form", "nome", "email"))
                .andExpect(content().string(containsString("Informe um e-mail válido.")))
                .andExpect(content().string(not(containsString("senhaCegaDeTeste"))));
    }

    @Test
    void valorNumericoInvalidoRecebeMensagemLegivelNoFormulario() throws Exception {
        long evento = eventoDe(ORGANIZADOR);
        mvc.perform(post("/organizador/eventos/{id}/atividades", evento)
                        .with(user(ORGANIZADOR).roles("ORGANIZADOR")).with(csrf())
                        .param("vagas", "abc"))
                .andExpect(status().isOk())
                .andExpect(model().attributeHasFieldErrors("form", "vagas"))
                .andExpect(content().string(containsString("Informe um número inteiro válido.")));
    }

    @Test
    void postDeFormularioInvalidoTambemProtegeEventoDeOutroOrganizador() throws Exception {
        mvc.perform(post("/organizador/eventos/{id}", eventoDe(SEGUNDO_ORGANIZADOR))
                        .with(user(ORGANIZADOR).roles("ORGANIZADOR")).with(csrf())
                        .param("titulo", ""))
                .andExpect(status().isForbidden())
                .andExpect(view().name("error/403"));
    }

    private long eventoDe(String email) {
        return eventos.findByOrganizadorEmailIgnoreCaseOrderByDataInicioDescIdDesc(email)
                .getFirst().getId();
    }
}
