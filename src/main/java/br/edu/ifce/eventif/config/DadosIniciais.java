package br.edu.ifce.eventif.config;

import br.edu.ifce.eventif.model.*;
import br.edu.ifce.eventif.repository.*;
import java.time.Clock;
import java.time.LocalDate;
import java.util.Set;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

@Component
public class DadosIniciais implements ApplicationRunner {
    private final PerfilRepository perfis;
    private final UsuarioRepository usuarios;
    private final CategoriaRepository categorias;
    private final EventoRepository eventos;
    private final AtividadeRepository atividades;
    private final CargaInicialRepository cargas;
    private final PasswordEncoder senhas;
    private final Clock relogio;

    @Value("${eventif.demo}") private boolean demo;
    @Value("${eventif.admin.email}") private String emailAdmin;
    @Value("${eventif.admin.password}") private String senhaAdmin;
    @Value("${eventif.participante.password}") private String senhaParticipante;
    @Value("${eventif.organizador.password}") private String senhaOrganizador;

    public DadosIniciais(PerfilRepository perfis, UsuarioRepository usuarios, CategoriaRepository categorias,
                         EventoRepository eventos, AtividadeRepository atividades, CargaInicialRepository cargas,
                         PasswordEncoder senhas, Clock relogio) {
        this.perfis = perfis;
        this.usuarios = usuarios;
        this.categorias = categorias;
        this.eventos = eventos;
        this.atividades = atividades;
        this.cargas = cargas;
        this.senhas = senhas;
        this.relogio = relogio;
    }

    @Override
    @Transactional
    public void run(ApplicationArguments argumentos) {
        Perfil admin = perfil("ROLE_ADMIN");
        Perfil participante = perfil("ROLE_PARTICIPANTE");
        Perfil organizador = perfil("ROLE_ORGANIZADOR");
        if (usuarios.findByEmailIgnoreCase(emailAdmin).isEmpty()) {
            criarConta("Administração EventIF", emailAdmin, senhaAdmin, admin);
        }
        if (!demo || cargas.existsById("demonstracao-v1")) {
            return;
        }
        criarConta("Marina Costa", "participante@eventif.test", senhaParticipante, participante);
        Usuario ana = criarConta("Ana Ribeiro", "organizador@eventif.test", senhaOrganizador, organizador);
        Usuario caio = criarConta("Caio Mendes", "organizador2@eventif.test", senhaOrganizador, organizador);
        Categoria tecnologia = categorias.save(new Categoria("Tecnologia"));
        Categoria extensao = categorias.save(new Categoria("Extensão"));
        LocalDate data = LocalDate.now(relogio).plusDays(15);
        Evento semana = novoEvento("Semana da Computação", "Pesquisadores, estudantes e profissionais compartilham projetos de software e experiências de laboratório.",
            "Campus Fortaleza · Auditório Central", data, tecnologia, ana);
        atividade(semana, "Software aberto na pesquisa", TipoAtividade.PALESTRA, "Luana Rocha", data, 9, 2, 60);
        atividade(semana, "Laboratório de aplicações web", TipoAtividade.OFICINA, "Pedro Lima", data, 14, 3, 24);
        LocalDate inicioJornada = data.plusDays(7);
        Evento jornada = novoEvento("Jornada de Extensão", "Encontro de projetos que aproximam o campus e a comunidade. Conheça os resultados e participe das oficinas.",
            "Campus Fortaleza · Bloco de Extensão", inicioJornada, extensao, caio);
        atividade(jornada, "Projetos com a comunidade", TipoAtividade.MINICURSO, "Beatriz Alves", inicioJornada, 8, 4, 30);
        cargas.save(new CargaInicial("demonstracao-v1"));
    }

    private Perfil perfil(String nome) {
        return perfis.findByNome(nome).orElseGet(() -> perfis.save(new Perfil(nome)));
    }

    private Usuario criarConta(String nome, String email, String senha, Perfil perfil) {
        if (senha == null || senha.length() < 12 || senha.getBytes(java.nio.charset.StandardCharsets.UTF_8).length > 72) {
            throw new IllegalStateException("Configure uma senha inicial de pelo menos 12 caracteres e no máximo 72 bytes para " + email);
        }
        return usuarios.save(new Usuario(nome, email, senhas.encode(senha), Set.of(perfil)));
    }

    private Evento novoEvento(String titulo, String descricao, String local, LocalDate data, Categoria categoria, Usuario organizador) {
        Evento evento = new Evento(titulo, descricao, local, data, data.plusDays(1), categoria, organizador);
        evento.publicar();
        return eventos.save(evento);
    }

    private void atividade(Evento evento, String titulo, TipoAtividade tipo, String pessoa, LocalDate data, int hora, int duracao, int vagas) {
        atividades.save(new Atividade(titulo, tipo, pessoa, data.atTime(hora, 0), data.atTime(hora + duracao, 0), duracao, vagas, evento));
    }
}
