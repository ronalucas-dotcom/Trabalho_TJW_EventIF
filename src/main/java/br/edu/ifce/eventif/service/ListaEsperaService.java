package br.edu.ifce.eventif.service;

import br.edu.ifce.eventif.exception.RegraNegocioException;
import br.edu.ifce.eventif.model.*;
import br.edu.ifce.eventif.repository.*;
import java.time.Clock;
import java.time.LocalDateTime;
import java.util.List;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class ListaEsperaService {
    private final EsperaRepository esperas;
    private final InscricaoRepository inscricoes;
    private final UsuarioRepository usuarios;
    private final Clock relogio;

    public ListaEsperaService(EsperaRepository esperas, InscricaoRepository inscricoes,
                              UsuarioRepository usuarios, Clock relogio) {
        this.esperas = esperas;
        this.inscricoes = inscricoes;
        this.usuarios = usuarios;
        this.relogio = relogio;
    }

    @Transactional(readOnly = true)
    public List<Espera> minhas(String email) {
        return esperas.findByUsuarioEmailAndAtividadeEventoStatusAndAtividadeInicioAfterOrderById(
            Usuario.normalizarEmail(email), StatusEvento.PUBLICADO, LocalDateTime.now(relogio));
    }

    // Os serviços chamadores já detêm o bloqueio do evento e da atividade.
    void adicionar(Usuario pessoa, Atividade atividade) {
        if (esperas.findByUsuarioIdAndAtividadeId(pessoa.getId(), atividade.getId()).isPresent()) {
            throw new RegraNegocioException("Você já está na lista de espera.");
        }
        esperas.save(new Espera(pessoa, atividade));
    }

    void retirar(Usuario pessoa, Atividade atividade) {
        Espera pedido = esperas.findByUsuarioIdAndAtividadeId(pessoa.getId(), atividade.getId())
            .orElseThrow(() -> new RegraNegocioException("Você não possui espera para esta atividade. Consulte suas inscrições."));
        esperas.delete(pedido);
    }

    void preencherVagas(Atividade atividade) {
        LocalDateTime agora = LocalDateTime.now(relogio);
        if (atividade.getEvento().getStatus() != StatusEvento.PUBLICADO || !agora.isBefore(atividade.getInicio())) return;
        List<Espera> fila = esperas.findByAtividadeIdOrderById(atividade.getId());
        if (fila.isEmpty()) return;
        long livres = atividade.getVagas() - inscricoes.countByAtividadeId(atividade.getId());
        if (livres <= 0) return;

        // Bloquear em ordem de pessoa evita ciclos entre liberações simultâneas em eventos distintos.
        // A distribuição respeita a ordem de entrada na fila, sob os bloqueios adquiridos.
        usuarios.bloquearEmOrdem(fila.stream().map(e -> e.getUsuario().getId()).toList());
        for (Espera pedido : fila) {
            Usuario pessoa = pedido.getUsuario();
            if (pessoa.isAtivo() && pessoa.temPerfil(Perfil.PARTICIPANTE)
                && inscricoes.contarSobreposicoes(pessoa.getId(), atividade.getInicio(), atividade.getFim()) == 0) {
                inscricoes.save(new Inscricao(pessoa, atividade, agora));
                livres--;
            }
            esperas.delete(pedido);
            if (livres == 0) break;
        }
    }
}
