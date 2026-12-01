package br.edu.ifce.eventif.form;

import br.edu.ifce.eventif.model.Evento;
import jakarta.validation.constraints.*;
import java.time.LocalDate;
import org.springframework.format.annotation.DateTimeFormat;

public class EventoForm {
    @NotBlank(message = "Informe o título.")
    @Size(max = 160, message = "Use até 160 caracteres.")
    private String titulo;

    @NotBlank(message = "Descreva o evento.")
    @Size(max = 5000, message = "Use até 5.000 caracteres.")
    private String descricao;

    @NotBlank(message = "Informe o local.")
    @Size(max = 180, message = "Use até 180 caracteres.")
    private String local;

    @NotNull(message = "Informe a data inicial.")
    @DateTimeFormat(iso = DateTimeFormat.ISO.DATE)
    private LocalDate dataInicio;

    @NotNull(message = "Informe a data final.")
    @DateTimeFormat(iso = DateTimeFormat.ISO.DATE)
    private LocalDate dataFim;

    @NotNull(message = "Selecione uma categoria.")
    @Positive(message = "Selecione uma categoria válida.")
    private Long categoriaId;

    public static EventoForm de(Evento origem) {
        EventoForm form = new EventoForm();
        form.titulo = origem.getTitulo();
        form.descricao = origem.getDescricao();
        form.local = origem.getLocal();
        form.dataInicio = origem.getDataInicio();
        form.dataFim = origem.getDataFim();
        form.categoriaId = origem.getCategoria().getId();
        return form;
    }

    public String getTitulo() { return titulo; }
    public void setTitulo(String titulo) { this.titulo = titulo; }

    public String getDescricao() { return descricao; }
    public void setDescricao(String descricao) { this.descricao = descricao; }

    public String getLocal() { return local; }
    public void setLocal(String local) { this.local = local; }

    public LocalDate getDataInicio() { return dataInicio; }
    public void setDataInicio(LocalDate dataInicio) { this.dataInicio = dataInicio; }

    public LocalDate getDataFim() { return dataFim; }
    public void setDataFim(LocalDate dataFim) { this.dataFim = dataFim; }

    public Long getCategoriaId() { return categoriaId; }
    public void setCategoriaId(Long categoriaId) { this.categoriaId = categoriaId; }
}
