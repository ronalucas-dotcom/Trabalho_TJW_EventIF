package br.edu.ifce.eventif;

import br.edu.ifce.eventif.config.DadosIniciais;
import br.edu.ifce.eventif.model.*;
import br.edu.ifce.eventif.repository.*;
import java.time.Clock;
import java.time.LocalDate;
import java.util.Locale;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.mock.web.MockHttpSession;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.containsString;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.security.test.web.servlet.response.SecurityMockMvcResultMatchers.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class FluxosWebTest {
    @Autowired MockMvc mvc;
    @Autowired DadosIniciais dados;
    @Autowired CategoriaRepository categorias;
    @Autowired UsuarioRepository usuarios;
    @Autowired EventoRepository eventos;
    @Autowired AtividadeRepository atividades;
    @Autowired InscricaoRepository inscricoes;
    @Autowired Clock relogio;

    private static final String ORGANIZADOR = "organizador@eventif.test";
    private static final String PARTICIPANTE = "participante@eventif.test";
    private static final String ADMIN = "admin@eventif.test";
    private static final String SENHA_ORG = "Demo-Organizador-2026!";

    @Test
    void repetirCargaMantemRegistrosEPermissoes() {
        long[] antes = {usuarios.count(), eventos.count(), atividades.count(), categorias.count()};
        dados.run(null);
        assertThat(new long[]{usuarios.count(), eventos.count(), atividades.count(), categorias.count()}).containsExactly(antes);
        assertThat(usuarios.findByEmailIgnoreCase(PARTICIPANTE).orElseThrow().getSenha()).startsWith("$2");
    }

    @ParameterizedTest
    @CsvSource({
        "participante@eventif.test,Demo-Participante-2026!,/participante/inscricoes,/admin/usuarios",
        "organizador@eventif.test,Demo-Organizador-2026!,/organizador/eventos,/participante/inscricoes",
        "admin@eventif.test,Demo-Admin-2026!,/admin/usuarios,/organizador/eventos"
    })
    void perfisPossuemAcessoEspecifico(String email, String senha, String permitido, String negado) throws Exception {
        MockHttpSession sessao = entrar(email, senha);
        mvc.perform(get(permitido).session(sessao)).andExpect(status().isOk());
        mvc.perform(get(negado).session(sessao)).andExpect(status().isForbidden());
    }

    @Test
    void visitanteLoginCsrfELogout() throws Exception {
        mvc.perform(get("/admin/categorias")).andExpect(redirectedUrl("http://localhost/login"));
        mvc.perform(get("/cadastro")).andExpect(status().isOk());
        mvc.perform(post("/cadastro")).andExpect(status().isForbidden());
        mvc.perform(post("/login").with(csrf()).param("username", ADMIN).param("password", "incorreta"))
            .andExpect(unauthenticated()).andExpect(redirectedUrl("/login?error"));
        MockHttpSession admin = entrar(ADMIN, "Demo-Admin-2026!");
        mvc.perform(post("/admin/categorias").param("nome", "Inválida").session(admin)).andExpect(status().isForbidden());
        mvc.perform(post("/logout").session(admin).with(csrf())).andExpect(redirectedUrl("/login?logout"));
        assertThat(admin.isInvalid()).isTrue();
    }

    @Test
    void administradorGerenciaCategoriasEPerfisSemManterSessaoAntiga() throws Exception {
        MockHttpSession admin = entrar(ADMIN, "Demo-Admin-2026!");
        sucesso(admin, post("/admin/categorias").param("nome", "Categoria de avaliação"));
        Long categoria = categorias.findByNomeIgnoreCase("Categoria de avaliação").orElseThrow().getId();
        mvc.perform(get("/admin/categorias/{id}/editar", categoria).session(admin)).andExpect(status().isOk());
        sucesso(admin, post("/admin/categorias/{id}", categoria).param("nome", "Categoria revisada"));
        sucesso(admin, post("/admin/categorias/{id}/excluir", categoria));
        assertThat(categorias.existsById(categoria)).isFalse();

        String email = "perfil@eventif.test";
        cadastrar(email, "Perfil de avaliação");
        MockHttpSession anterior = entrar(email, "Senha-Academica-2026!");
        Long id = usuarios.findByEmailIgnoreCase(email).orElseThrow().getId();
        sucesso(admin, post("/admin/usuarios/{id}/organizador", id).param("conceder", "true"));
        mvc.perform(get("/participante/inscricoes").session(anterior)).andExpect(redirectedUrl("/login?expirado"));
        MockHttpSession dupla = entrar(email, "Senha-Academica-2026!");
        mvc.perform(get("/participante/inscricoes").session(dupla)).andExpect(status().isOk());
        mvc.perform(get("/organizador/eventos").session(dupla)).andExpect(status().isOk());
        sucesso(admin, post("/admin/usuarios/{id}/organizador", id).param("conceder", "false"));
        mvc.perform(get("/organizador/eventos").session(dupla)).andExpect(redirectedUrl("/login?expirado"));
        mvc.perform(get("/organizador/eventos").session(entrar(email, "Senha-Academica-2026!"))).andExpect(status().isForbidden());
    }

    @Test
    void doRascunhoAoCertificadoComVagasECancelamento() throws Exception {
        String email = "avaliacao@eventif.test";
        String titulo = "Encontro de pesquisa aplicada";
        cadastrar(email, "Alice Moreira");
        MockHttpSession alice = entrar(email.toUpperCase(Locale.ROOT), "Senha-Academica-2026!");
        MockHttpSession outro = entrar(PARTICIPANTE, "Demo-Participante-2026!");
        MockHttpSession ana = entrar(ORGANIZADOR, SENHA_ORG);
        MockHttpSession caio = entrar("organizador2@eventif.test", SENHA_ORG);
        LocalDate dia = LocalDate.now(relogio).plusDays(30);
        Long categoria = categorias.findByNomeIgnoreCase("Tecnologia").orElseThrow().getId();
        sucesso(ana, post("/organizador/eventos").param("titulo", titulo).param("descricao", "Encontro entre laboratórios")
            .param("categoriaId", categoria.toString()).param("local", "Auditório").param("dataInicio", dia.toString())
            .param("dataFim", dia.toString()));
        Long evento = eventos.findByOrganizadorEmailIgnoreCaseOrderByDataInicioDescIdDesc(ORGANIZADOR).stream()
            .filter(e -> e.getTitulo().equals(titulo)).findFirst().orElseThrow().getId();
        String gestao = "/organizador/eventos/" + evento;
        mvc.perform(get("/eventos/{id}", evento)).andExpect(status().isNotFound());
        mvc.perform(get(gestao + "/editar").session(caio)).andExpect(status().isForbidden());
        mvc.perform(post(gestao + "/publicar").session(caio).with(csrf())).andExpect(status().isForbidden());
        sucesso(ana, post(gestao + "/atividades").param("titulo", "Oficina de dados").param("tipo", "OFICINA")
            .param("ministrante", "Prof. Lima").param("inicio", dia + "T08:00").param("fim", dia + "T11:00")
            .param("cargaHoraria", "3").param("vagas", "1"));
        Long atividade = atividades.findByEventoIdOrderByInicioAscIdAsc(evento).getFirst().getId();
        sucesso(ana, post(gestao + "/publicar"));
        mvc.perform(get("/").param("categoria", categoria.toString())).andExpect(status().isOk())
            .andExpect(content().string(containsString(titulo)));
        mvc.perform(get("/eventos/{id}", evento)).andExpect(status().isOk())
            .andExpect(content().string(containsString("Oficina de dados")));
        String inscricaoUrl = "/participante/atividades/" + atividade + "/inscrever";
        sucesso(alice, post(inscricaoUrl));
        Long inscricao = inscricoes.findByUsuarioEmailOrderByAtividadeInicioDescIdDesc(email).getFirst().getId();
        mvc.perform(post("/participante/inscricoes/{id}/cancelar", inscricao).session(outro).with(csrf()))
            .andExpect(status().isForbidden());
        mvc.perform(post(inscricaoUrl).session(outro).with(csrf())).andExpect(flash().attributeExists("erro"));
        String esperaUrl = "/participante/atividades/" + atividade + "/espera";
        sucesso(outro, post(esperaUrl));
        mvc.perform(get("/participante/inscricoes").session(outro)).andExpect(content().string(containsString("Sair da lista de espera")));
        sucesso(outro, post(esperaUrl + "/sair"));
        sucesso(outro, post(esperaUrl));
        sucesso(alice, post("/participante/inscricoes/{id}/cancelar", inscricao));
        Long promovida = inscricoes.findByUsuarioEmailOrderByAtividadeInicioDescIdDesc(PARTICIPANTE).getFirst().getId();
        sucesso(outro, post("/participante/inscricoes/{id}/cancelar", promovida));
        assertThat(inscricoes.countByAtividadeId(atividade)).isZero();
        sucesso(alice, post(inscricaoUrl));
        Long confirmada = inscricoes.findByUsuarioEmailOrderByAtividadeInicioDescIdDesc(email).getFirst().getId();
        String turma = gestao + "/atividades/" + atividade;
        mvc.perform(get(turma + "/inscritos").session(ana)).andExpect(content().string(containsString("Alice Moreira")));
        sucesso(ana, post(turma + "/presenca").param("presentes", confirmada.toString()));
        String certificado = "/participante/eventos/" + evento + "/certificado";
        mvc.perform(get(certificado).session(alice)).andExpect(status().isUnprocessableEntity());
        sucesso(ana, post(gestao + "/encerrar"));
        mvc.perform(get("/participante/inscricoes").session(alice)).andExpect(content().string(containsString(certificado)));
        mvc.perform(get(certificado).session(outro)).andExpect(status().isUnprocessableEntity());
        mvc.perform(get(certificado + ".pdf").session(outro)).andExpect(status().isUnprocessableEntity());
        mvc.perform(get(certificado).session(alice)).andExpect(status().isOk())
            .andExpect(content().string(containsString("Alice Moreira")))
            .andExpect(content().string(containsString(titulo))).andExpect(content().string(containsString("3 h")));
        byte[] arquivo = mvc.perform(get(certificado + ".pdf").session(alice)).andExpect(status().isOk())
            .andExpect(content().contentType("application/pdf")).andReturn().getResponse().getContentAsByteArray();
        var leitor = new org.openpdf.text.pdf.PdfReader(arquivo);
        try {
            assertThat(leitor.getNumberOfPages()).isOne();
            assertThat(new org.openpdf.text.pdf.parser.PdfTextExtractor(leitor).getTextFromPage(1))
                .contains("Alice Moreira", titulo, "3 h");
        } finally {
            leitor.close();
        }
    }

    private void cadastrar(String email, String nome) throws Exception {
        mvc.perform(post("/cadastro").with(csrf()).param("nome", nome).param("email", email)
            .param("senha", "Senha-Academica-2026!")).andExpect(redirectedUrl("/login"));
    }

    private MockHttpSession entrar(String email, String senha) throws Exception {
        return (MockHttpSession) mvc.perform(post("/login").with(csrf()).param("username", email).param("password", senha))
            .andExpect(authenticated()).andReturn().getRequest().getSession(false);
    }

    private ResultActions sucesso(MockHttpSession sessao, MockHttpServletRequestBuilder pedido) throws Exception {
        return mvc.perform(pedido.session(sessao).with(csrf())).andExpect(status().is3xxRedirection())
            .andExpect(flash().attributeExists("sucesso"));
    }
}
