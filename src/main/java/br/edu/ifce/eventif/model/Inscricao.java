package br.edu.ifce.eventif.model;

import jakarta.persistence.*;
import java.time.LocalDateTime;

@Entity
@Table(name = "inscricoes",
    uniqueConstraints = @UniqueConstraint(name = "uk_inscricao_usuario_atividade", columnNames = {"usuario_id", "atividade_id"}),
    indexes = @Index(name = "ix_inscricao_atividade", columnList = "atividade_id"))
public class Inscricao {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false)
    private LocalDateTime dataHora;

    @Column(nullable = false)
    private boolean presente;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "usuario_id", nullable = false, updatable = false)
    private Usuario usuario;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "atividade_id", nullable = false, updatable = false)
    private Atividade atividade;

    protected Inscricao() {}

    public Inscricao(Usuario usuario, Atividade atividade, LocalDateTime dataHora) {
        this.usuario = usuario;
        this.atividade = atividade;
        this.dataHora = dataHora;
    }

    public void registrarPresenca(boolean presente) { this.presente = presente; }
    public Long getId() { return id; }
    public Usuario getUsuario() { return usuario; }
    public Atividade getAtividade() { return atividade; }
    public boolean isPresente() { return presente; }
    public LocalDateTime getDataHora() { return dataHora; }
}
