package br.edu.ifce.eventif.service;

import br.edu.ifce.eventif.model.Atividade;
import java.time.LocalDateTime;

public record InscricaoParticipante(Long id, Atividade atividade, LocalDateTime dataHora,
                                  boolean presente, boolean cancelavel, boolean certificadoDisponivel) {}
