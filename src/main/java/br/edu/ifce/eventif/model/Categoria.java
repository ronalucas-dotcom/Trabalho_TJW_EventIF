package br.edu.ifce.eventif.model;

import jakarta.persistence.*;
import java.util.ArrayList;
import java.util.List;

@Entity
@Table(name = "categorias")
public class Categoria {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, unique = true, length = 90)
    private String nome;

    @OneToMany(mappedBy = "categoria")
    private List<Evento> eventos = new ArrayList<>();

    protected Categoria() {}

    public Categoria(String nome) {
        this.nome = nome.strip();
    }

    public void renomear(String nome) {
        this.nome = nome.strip();
    }

    public Long getId() { return id; }
    public String getNome() { return nome; }
    public List<Evento> getEventos() { return List.copyOf(eventos); }
}
