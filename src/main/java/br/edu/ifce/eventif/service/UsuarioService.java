package br.edu.ifce.eventif.service;

import br.edu.ifce.eventif.exception.RecursoNaoEncontradoException;
import br.edu.ifce.eventif.exception.RegraNegocioException;
import br.edu.ifce.eventif.form.CadastroForm;
import br.edu.ifce.eventif.model.*;
import br.edu.ifce.eventif.repository.*;
import br.edu.ifce.eventif.security.PerfisAlterados;
import jakarta.validation.Valid;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Set;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.validation.annotation.Validated;

@Service
@Validated
@Transactional(readOnly = true)
public class UsuarioService {
    private final UsuarioRepository usuarios;
    private final PerfilRepository perfis;
    private final PasswordEncoder senhas;
    private final ApplicationEventPublisher eventos;

    public UsuarioService(UsuarioRepository usuarios, PerfilRepository perfis, PasswordEncoder senhas,
                          ApplicationEventPublisher eventos) {
        this.usuarios = usuarios;
        this.perfis = perfis;
        this.senhas = senhas;
        this.eventos = eventos;
    }

    @Transactional
    public void cadastrar(@Valid CadastroForm form) {
        String email = Usuario.normalizarEmail(form.getEmail());
        if (usuarios.existsByEmailIgnoreCase(email)) {
            throw emailEmUso();
        }
        if (form.getSenha().getBytes(StandardCharsets.UTF_8).length > 72) {
            throw new RegraNegocioException("A senha ultrapassa o limite de 72 bytes. Reduza o número de caracteres.");
        }
        Perfil participante = perfil(Perfil.PARTICIPANTE);
        Usuario usuario = new Usuario(form.getNome(), email, senhas.encode(form.getSenha()), Set.of(participante));
        try {
            usuarios.saveAndFlush(usuario);
        } catch (DataIntegrityViolationException ex) {
            // A restrição única também alcança cadastros simultâneos do mesmo e-mail.
            throw emailEmUso();
        }
    }

    @PreAuthorize("hasRole('ADMIN')")
    public List<Usuario> listarUsuarios() {
        return usuarios.findAllByOrderByNomeAscIdAsc();
    }

    @Transactional
    @PreAuthorize("hasRole('ADMIN')")
    public void definirOrganizador(Long usuarioId, boolean conceder) {
        Usuario usuario = usuarios.bloquearPorId(usuarioId)
            .orElseThrow(() -> new RecursoNaoEncontradoException("Usuário não encontrado."));
        if (usuario.isOrganizador() == conceder) return;
        if (conceder) {
            usuario.concederPerfil(perfil(Perfil.ORGANIZADOR));
        } else {
            usuario.retirarPerfil(Perfil.ORGANIZADOR);
        }
        eventos.publishEvent(new PerfisAlterados(usuario.getEmail()));
    }

    private Perfil perfil(String nome) {
        return perfis.findByNome(nome)
            .orElseThrow(() -> new RegraNegocioException("O perfil solicitado está indisponível."));
    }

    private static RegraNegocioException emailEmUso() {
        return new RegraNegocioException("Já existe uma conta com este e-mail.");
    }
}
