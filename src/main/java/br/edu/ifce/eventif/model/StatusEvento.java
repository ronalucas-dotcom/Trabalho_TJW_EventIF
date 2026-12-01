package br.edu.ifce.eventif.model;

public enum StatusEvento {
    RASCUNHO("Rascunho"),
    PUBLICADO("Publicado"),
    ENCERRADO("Encerrado");

    private final String descricao;

    StatusEvento(String descricao) { this.descricao = descricao; }
    public String getDescricao() { return descricao; }
}
