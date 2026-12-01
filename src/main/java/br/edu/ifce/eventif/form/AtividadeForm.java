package br.edu.ifce.eventif.form;

import br.edu.ifce.eventif.model.Atividade;
import jakarta.validation.constraints.*;
import java.time.LocalDateTime;
import br.edu.ifce.eventif.model.TipoAtividade;
import org.springframework.format.annotation.DateTimeFormat;

public class AtividadeForm {
    @NotBlank(message = "Informe o título da atividade.")
    @Size(max = 160, message = "Use até 160 caracteres.")
    private String titulo;

    @NotNull(message = "Selecione o tipo da atividade.")
    private TipoAtividade tipo;

    @NotBlank(message = "Informe quem ministrará a atividade.")
    @Size(max = 120, message = "Use até 120 caracteres.")
    private String ministrante;

    @NotNull(message = "Informe o início.")
    @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME)
    private LocalDateTime inicio;

    @NotNull(message = "Informe o término.")
    @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME)
    private LocalDateTime fim;

    @NotNull(message = "Informe a carga horária.")
    @Positive(message = "A carga horária deve ser positiva.")
    private Integer cargaHoraria;

    @NotNull(message = "Informe o número de vagas.")
    @Positive(message = "O número de vagas deve ser positivo.")
    private Integer vagas;

    public static AtividadeForm de(Atividade origem) {
        AtividadeForm form = new AtividadeForm();
        form.titulo = origem.getTitulo();
        form.tipo = origem.getTipo();
        form.ministrante = origem.getMinistrante();
        form.inicio = origem.getInicio();
        form.fim = origem.getFim();
        form.cargaHoraria = origem.getCargaHoraria();
        form.vagas = origem.getVagas();
        return form;
    }

    public String getTitulo() { return titulo; }
    public void setTitulo(String titulo) { this.titulo = titulo; }

    public TipoAtividade getTipo() { return tipo; }
    public void setTipo(TipoAtividade tipo) { this.tipo = tipo; }

    public String getMinistrante() { return ministrante; }
    public void setMinistrante(String ministrante) { this.ministrante = ministrante; }

    public LocalDateTime getInicio() { return inicio; }
    public void setInicio(LocalDateTime inicio) { this.inicio = inicio; }

    public LocalDateTime getFim() { return fim; }
    public void setFim(LocalDateTime fim) { this.fim = fim; }

    public Integer getCargaHoraria() { return cargaHoraria; }
    public void setCargaHoraria(Integer cargaHoraria) { this.cargaHoraria = cargaHoraria; }

    public Integer getVagas() { return vagas; }
    public void setVagas(Integer vagas) { this.vagas = vagas; }
}
