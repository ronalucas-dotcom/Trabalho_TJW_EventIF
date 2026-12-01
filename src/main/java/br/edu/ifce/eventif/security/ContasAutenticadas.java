package br.edu.ifce.eventif.security;

import br.edu.ifce.eventif.model.Perfil;
import br.edu.ifce.eventif.model.Usuario;
import br.edu.ifce.eventif.repository.UsuarioRepository;
import org.springframework.security.core.userdetails.*;
import org.springframework.stereotype.Service;

@Service
public class ContasAutenticadas implements UserDetailsService {
    private final UsuarioRepository usuarios;

    public ContasAutenticadas(UsuarioRepository usuarios) {
        this.usuarios = usuarios;
    }

    @Override
    public UserDetails loadUserByUsername(String email) {
        Usuario usuario = usuarios.findByEmailIgnoreCase(email.strip())
            .orElseThrow(() -> new UsernameNotFoundException("Conta não encontrada."));
        return User.withUsername(usuario.getEmail())
            .password(usuario.getSenha())
            .disabled(!usuario.isAtivo())
            .authorities(usuario.getPerfis().stream().map(Perfil::getNome).toArray(String[]::new))
            .build();
    }
}
