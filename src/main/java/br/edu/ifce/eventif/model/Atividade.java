package br.edu.ifce.eventif.model;

import jakarta.persistence.*;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

@Entity
@Table(name = "atividades", indexes = {
    @Index(name = "idx_atividades_evento_inicio", columnList = "evento_id,inicio")
})
public class Atividade {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, length = 160)
    private String titulo;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 16)
    private TipoAtividade tipo;

    @Column(nullable = false, length = 120)
    private String ministrante;

    @Column(nullable = false)
    private LocalDateTime inicio;

    @Column(nullable = false)
    private LocalDateTime fim;

    @Column(name = "carga_horaria", nullable = false)
    private int cargaHoraria;

    @Column(nullable = false)
    private int vagas;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "evento_id", nullable = false, updatable = false)
    private Evento evento;

    @OneToMany(mappedBy = "atividade")
    private List<Inscricao> inscricoes = new ArrayList<>();

    protected Atividade() {}

    public Atividade(String titulo, TipoAtividade tipo, String ministrante, LocalDateTime inicio,
                     LocalDateTime fim, int cargaHoraria, int vagas, Evento evento) {
        this.evento = evento;
        atualizar(titulo, tipo, ministrante, inicio, fim, cargaHoraria, vagas);
    }

    public void atualizar(String titulo, TipoAtividade tipo, String ministrante, LocalDateTime inicio,
                          LocalDateTime fim, int cargaHoraria, int vagas) {
        this.titulo = titulo.strip();
        this.tipo = tipo;
        this.ministrante = ministrante.strip();
        this.inicio = inicio;
        this.fim = fim;
        this.cargaHoraria = cargaHoraria;
        this.vagas = vagas;
    }

    public Long getId() { return id; }
    public String getTitulo() { return titulo; }
    public TipoAtividade getTipo() { return tipo; }
    public String getMinistrante() { return ministrante; }
    public LocalDateTime getInicio() { return inicio; }
    public LocalDateTime getFim() { return fim; }
    public int getCargaHoraria() { return cargaHoraria; }
    public int getVagas() { return vagas; }
    public Evento getEvento() { return evento; }
    public List<Inscricao> getInscricoes() { return List.copyOf(inscricoes); }
}
