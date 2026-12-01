package br.edu.ifce.eventif.service;

import br.edu.ifce.eventif.exception.RecursoNaoEncontradoException;
import br.edu.ifce.eventif.exception.RegraNegocioException;
import br.edu.ifce.eventif.model.*;
import br.edu.ifce.eventif.repository.*;
import java.time.Clock;
import java.time.LocalDateTime;
import java.util.*;
import java.util.stream.Collectors;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional(readOnly = true)
public class InscricaoService {
    private final InscricaoRepository inscricoes;
    private final AtividadeRepository atividades;
    private final EventoRepository eventos;
    private final UsuarioRepository usuarios;
    private final Clock relogio;
    private final ListaEsperaService fila;

    public InscricaoService(InscricaoRepository inscricoes, AtividadeRepository atividades, EventoRepository eventos,
                            UsuarioRepository usuarios, Clock relogio, ListaEsperaService fila) {
        this.inscricoes = inscricoes;
        this.atividades = atividades;
        this.eventos = eventos;
        this.usuarios = usuarios;
        this.relogio = relogio;
        this.fila = fila;
    }

    @Transactional
    public void inscrever(String email, Long atividadeId) {
        solicitar(email, atividadeId, false);
    }

    @Transactional
    public void entrarNaEspera(String email, Long atividadeId) {
        solicitar(email, atividadeId, true);
    }

    private void solicitar(String email, Long atividadeId, boolean aguardar) {
        Atividade atividade = bloquearAtividade(atividadeId);
        Usuario usuario = participanteBloqueado(email);
        if (atividade.getEvento().getStatus() != StatusEvento.PUBLICADO) {
            throw new RegraNegocioException("As inscrições exigem um evento publicado.");
        }
        LocalDateTime agora = LocalDateTime.now(relogio);
        if (!agora.isBefore(atividade.getInicio())) {
            throw new RegraNegocioException("Esta atividade já começou.");
        }
        if (inscricoes.existsByUsuarioIdAndAtividadeId(usuario.getId(), atividadeId)) {
            throw new RegraNegocioException("Você já está inscrito nesta atividade.");
        }
        boolean lotada = inscricoes.countByAtividadeId(atividadeId) >= atividade.getVagas();
        if (lotada && !aguardar) {
            throw new RegraNegocioException("As vagas desta atividade estão esgotadas.");
        }
        if (!lotada && aguardar) {
            throw new RegraNegocioException("Há uma vaga disponível. Faça sua inscrição na programação do evento.");
        }
        if (inscricoes.contarSobreposicoes(usuario.getId(), atividade.getInicio(), atividade.getFim()) > 0) {
            throw new RegraNegocioException("O horário coincide com outra atividade em que você está inscrito.");
        }
        if (aguardar) {
            fila.adicionar(usuario, atividade);
        } else {
            inscricoes.save(new Inscricao(usuario, atividade, agora));
        }
    }

    @Transactional
    public void sairDaEspera(String email, Long atividadeId) {
        Atividade atividade = bloquearAtividade(atividadeId);
        fila.retirar(participanteBloqueado(email), atividade);
    }

    @Transactional
    public void cancelar(String email, Long inscricaoId) {
        Long atividadeId = inscricoes.buscarAtividadeId(inscricaoId).orElseThrow(InscricaoService::inscricaoAusente);
        Atividade atividade = bloquearAtividade(atividadeId);
        Usuario participante = usuarioAtual(email);
        exigirPerfil(participante, Perfil.PARTICIPANTE);
        Inscricao inscricao = inscricoes.findById(inscricaoId).orElseThrow(InscricaoService::inscricaoAusente);
        if (!inscricao.getUsuario().getId().equals(participante.getId())) {
            throw new AccessDeniedException("A inscrição pertence a outro participante.");
        }
        if (!LocalDateTime.now(relogio).isBefore(atividade.getInicio())) {
            throw new RegraNegocioException("O cancelamento só é permitido antes do início da atividade.");
        }
        if (atividade.getEvento().getStatus() == StatusEvento.ENCERRADO) {
            throw new RegraNegocioException("O evento foi encerrado e as inscrições já estão consolidadas.");
        }
        inscricoes.delete(inscricao);
        fila.preencherVagas(atividade);
    }

    public List<InscricaoParticipante> minhasInscricoes(String email) {
        List<Inscricao> lista = inscricoes.findByUsuarioEmailOrderByAtividadeInicioDescIdDesc(Usuario.normalizarEmail(email));
        LocalDateTime agora = LocalDateTime.now(relogio);
        Set<Long> eventosComPresenca = lista.stream().filter(Inscricao::isPresente)
            .map(i -> i.getAtividade().getEvento().getId()).collect(Collectors.toSet());
        return lista.stream().map(i -> {
            Atividade atividade = i.getAtividade();
            Evento evento = atividade.getEvento();
            boolean encerrado = evento.getStatus() == StatusEvento.ENCERRADO;
            return new InscricaoParticipante(i.getId(), atividade, i.getDataHora(), i.isPresente(),
                !encerrado && agora.isBefore(atividade.getInicio()), encerrado && eventosComPresenca.contains(evento.getId()));
        }).toList();
    }

    public Certificado certificado(String email, Long eventoId) {
        Usuario usuario = usuarioAtual(email);
        exigirPerfil(usuario, Perfil.PARTICIPANTE);
        Evento evento = eventos.findById(eventoId).orElseThrow(InscricaoService::eventoAusente);
        if (evento.getStatus() != StatusEvento.ENCERRADO) {
            throw new RegraNegocioException("O certificado será liberado após o encerramento do evento.");
        }
        long horas = inscricoes.somarHorasPresentes(usuario.getId(), eventoId);
        if (horas == 0) {
            throw new RegraNegocioException("É preciso ter presença confirmada para emitir o certificado.");
        }
        return new Certificado(usuario.getNome(), evento.getTitulo(), horas);
    }

    public List<Inscricao> listarInscritos(String email, Long eventoId, Long atividadeId) {
        Atividade atividade = atividades.findById(atividadeId).orElseThrow(InscricaoService::atividadeAusente);
        exigirResponsavel(usuarioAtual(email), atividade, eventoId);
        return inscricoes.findByAtividadeIdOrderByUsuarioNomeAscIdAsc(atividadeId);
    }

    @Transactional
    public void registrarPresenca(String email, Long eventoId, Long atividadeId, Set<Long> presentes) {
        Atividade atividade = bloquearAtividade(atividadeId);
        exigirResponsavel(usuarioAtual(email), atividade, eventoId);
        if (atividade.getEvento().getStatus() == StatusEvento.ENCERRADO) {
            throw new RegraNegocioException("As presenças já foram consolidadas com o encerramento do evento.");
        }
        List<Inscricao> turma = inscricoes.findByAtividadeIdOrderByUsuarioNomeAscIdAsc(atividadeId);
        Set<Long> idsDaTurma = turma.stream().map(Inscricao::getId).collect(Collectors.toSet());
        if (!idsDaTurma.containsAll(presentes)) {
            throw new AccessDeniedException("A seleção contém uma inscrição que não pertence a esta atividade.");
        }
        turma.forEach(i -> i.registrarPresenca(presentes.contains(i.getId())));
    }

    // A mesma ordem nos fluxos de escrita impede corridas com o encerramento,
    // com a edição das vagas e com inscrições do mesmo usuário em outros eventos.
    private Atividade bloquearAtividade(Long atividadeId) {
        Long eventoId = atividades.buscarEventoId(atividadeId).orElseThrow(InscricaoService::atividadeAusente);
        eventos.buscarComBloqueio(eventoId).orElseThrow(InscricaoService::eventoAusente);
        return atividades.buscarComBloqueio(atividadeId).orElseThrow(InscricaoService::atividadeAusente);
    }

    private Usuario participanteBloqueado(String email) {
        Usuario usuario = usuarios.bloquearPorEmail(Usuario.normalizarEmail(email))
            .orElseThrow(() -> new AccessDeniedException("Conta indisponível."));
        exigirPerfil(usuario, Perfil.PARTICIPANTE);
        return usuario;
    }

    private Usuario usuarioAtual(String email) {
        return usuarios.findByEmailIgnoreCase(Usuario.normalizarEmail(email))
            .orElseThrow(() -> new AccessDeniedException("Conta indisponível."));
    }

    private static void exigirPerfil(Usuario usuario, String perfil) {
        if (!usuario.isAtivo() || !usuario.temPerfil(perfil)) {
            throw new AccessDeniedException("Sua conta não tem acesso a esta operação.");
        }
    }

    private static void exigirResponsavel(Usuario usuario, Atividade atividade, Long eventoId) {
        exigirPerfil(usuario, Perfil.ORGANIZADOR);
        Evento evento = atividade.getEvento();
        if (!evento.getId().equals(eventoId) || !evento.getOrganizador().getId().equals(usuario.getId())) {
            throw new AccessDeniedException("Esta atividade não pertence a um evento seu.");
        }
    }

    private static RecursoNaoEncontradoException atividadeAusente() {
        return new RecursoNaoEncontradoException("Atividade não encontrada.");
    }

    private static RecursoNaoEncontradoException eventoAusente() {
        return new RecursoNaoEncontradoException("Evento não encontrado.");
    }

    private static RecursoNaoEncontradoException inscricaoAusente() {
        return new RecursoNaoEncontradoException("Inscrição não encontrada.");
    }
}
