package br.edu.ifce.eventif.model;

import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

@Entity
@Table(name = "cargas_iniciais")
public class CargaInicial {
    @Id
    private String nome;

    protected CargaInicial() {}

    public CargaInicial(String nome) {
        this.nome = nome;
    }
}
