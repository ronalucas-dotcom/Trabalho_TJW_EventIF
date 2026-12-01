package br.edu.ifce.eventif.dto;

import br.edu.ifce.eventif.model.Atividade;

public record AtividadeDisponivel(Atividade atividade, long vagasRestantes) {}
