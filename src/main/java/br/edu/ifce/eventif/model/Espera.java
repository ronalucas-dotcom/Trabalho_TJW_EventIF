package br.edu.ifce.eventif.model;

import jakarta.persistence.*;
import org.hibernate.annotations.OnDelete;
import org.hibernate.annotations.OnDeleteAction;

@Entity
@Table(name = "lista_espera", uniqueConstraints = @UniqueConstraint(columnNames = {"usuario_id", "atividade_id"}),
    indexes = @Index(name = "idx_espera_atividade_ordem", columnList = "atividade_id,id"))
public class Espera {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "usuario_id", nullable = false, updatable = false)
    private Usuario usuario;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "atividade_id", nullable = false, updatable = false)
    @OnDelete(action = OnDeleteAction.CASCADE)
    private Atividade atividade;

    protected Espera() {}

    public Espera(Usuario usuario, Atividade atividade) {
        this.usuario = usuario;
        this.atividade = atividade;
    }

    public Long getId() { return id; }
    public Usuario getUsuario() { return usuario; }
    public Atividade getAtividade() { return atividade; }
}
