package br.edu.ifce.eventif.model;

import jakarta.persistence.*;
import java.util.Collections;
import java.util.HashSet;
import java.util.Locale;
import java.util.Set;

@Entity
@Table(name = "usuarios")
public class Usuario {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, length = 120)
    private String nome;

    @Column(nullable = false, unique = true, length = 254)
    private String email;

    @Column(nullable = false, length = 100)
    private String senha;

    @Column(nullable = false)
    private boolean ativo = true;

    @ManyToMany
    @JoinTable(name = "usuarios_perfis",
        joinColumns = @JoinColumn(name = "usuario_id"),
        inverseJoinColumns = @JoinColumn(name = "perfil_id"),
        uniqueConstraints = @UniqueConstraint(columnNames = {"usuario_id", "perfil_id"}))
    private Set<Perfil> perfis = new HashSet<>();

    protected Usuario() {}

    public Usuario(String nome, String email, String senhaCodificada, Set<Perfil> perfis) {
        this.nome = nome.strip();
        this.email = normalizarEmail(email);
        this.senha = senhaCodificada;
        this.perfis.addAll(perfis);
    }

    public static String normalizarEmail(String email) {
        return email.strip().toLowerCase(Locale.ROOT);
    }

    public void concederPerfil(Perfil perfil) { perfis.add(perfil); }
    public void retirarPerfil(String nomePerfil) {
        perfis.removeIf(perfil -> perfil.getNome().equals(nomePerfil));
    }
    public boolean temPerfil(String nomePerfil) {
        return perfis.stream().anyMatch(perfil -> perfil.getNome().equals(nomePerfil));
    }
    public boolean isOrganizador() { return temPerfil(Perfil.ORGANIZADOR); }

    public Long getId() { return id; }
    public String getNome() { return nome; }
    public String getEmail() { return email; }
    public String getSenha() { return senha; }
    public boolean isAtivo() { return ativo; }
    public Set<Perfil> getPerfis() { return Collections.unmodifiableSet(perfis); }
}
