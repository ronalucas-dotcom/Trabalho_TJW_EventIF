package br.edu.ifce.eventif.model;

import jakarta.persistence.*;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

@Entity
@Table(name = "eventos", indexes = {
    @Index(name = "idx_eventos_status_data", columnList = "status,data_inicio,id"),
    @Index(name = "idx_eventos_organizador", columnList = "organizador_id"),
    @Index(name = "idx_eventos_categoria", columnList = "categoria_id")
})
public class Evento {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, length = 160)
    private String titulo;

    @Column(nullable = false, length = 5000)
    private String descricao;

    @Column(nullable = false, length = 180)
    private String local;

    @Column(name = "data_inicio", nullable = false)
    private LocalDate dataInicio;

    @Column(name = "data_fim", nullable = false)
    private LocalDate dataFim;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 16)
    private StatusEvento status = StatusEvento.RASCUNHO;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "categoria_id", nullable = false)
    private Categoria categoria;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "organizador_id", nullable = false, updatable = false)
    private Usuario organizador;

    @OneToMany(mappedBy = "evento", cascade = CascadeType.REMOVE)
    private List<Atividade> atividades = new ArrayList<>();

    protected Evento() {}

    public Evento(String titulo, String descricao, String local, LocalDate dataInicio,
                  LocalDate dataFim, Categoria categoria, Usuario organizador) {
        this.organizador = organizador;
        atualizar(titulo, descricao, local, dataInicio, dataFim, categoria);
    }

    public void atualizar(String titulo, String descricao, String local, LocalDate dataInicio,
                          LocalDate dataFim, Categoria categoria) {
        this.titulo = titulo.strip();
        this.descricao = descricao.strip();
        this.local = local.strip();
        this.dataInicio = dataInicio;
        this.dataFim = dataFim;
        this.categoria = categoria;
    }

    public void publicar() { this.status = StatusEvento.PUBLICADO; }
    public void encerrar() { this.status = StatusEvento.ENCERRADO; }

    public Long getId() { return id; }
    public String getTitulo() { return titulo; }
    public String getDescricao() { return descricao; }
    public String getLocal() { return local; }
    public LocalDate getDataInicio() { return dataInicio; }
    public LocalDate getDataFim() { return dataFim; }
    public StatusEvento getStatus() { return status; }
    public Categoria getCategoria() { return categoria; }
    public Usuario getOrganizador() { return organizador; }
    public List<Atividade> getAtividades() { return List.copyOf(atividades); }
}
