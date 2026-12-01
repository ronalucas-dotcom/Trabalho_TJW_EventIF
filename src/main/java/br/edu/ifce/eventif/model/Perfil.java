package br.edu.ifce.eventif.model;

import jakarta.persistence.*;
import java.util.HashSet;
import java.util.Set;

@Entity
@Table(name = "perfis")
public class Perfil {
    public static final String PARTICIPANTE = "ROLE_PARTICIPANTE";
    public static final String ORGANIZADOR = "ROLE_ORGANIZADOR";
    public static final String ADMIN = "ROLE_ADMIN";

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, unique = true, length = 32)
    private String nome;

    @ManyToMany(mappedBy = "perfis")
    private Set<Usuario> usuarios = new HashSet<>();

    protected Perfil() {}

    public Perfil(String nome) {
        if (!Set.of(PARTICIPANTE, ORGANIZADOR, ADMIN).contains(nome)) {
            throw new IllegalArgumentException("Perfil desconhecido.");
        }
        this.nome = nome;
    }

    public Long getId() { return id; }
    public String getNome() { return nome; }
}
