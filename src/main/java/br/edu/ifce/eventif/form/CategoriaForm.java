package br.edu.ifce.eventif.form;

import br.edu.ifce.eventif.model.Categoria;
import jakarta.validation.constraints.*;

public class CategoriaForm {
    @NotBlank(message = "Informe o nome da categoria.")
    @Size(max = 90, message = "Use até 90 caracteres.")
    private String nome;

    public static CategoriaForm de(Categoria origem) {
        CategoriaForm form = new CategoriaForm();
        form.nome = origem.getNome();
        return form;
    }

    public String getNome() { return nome; }
    public void setNome(String nome) { this.nome = nome; }
}
