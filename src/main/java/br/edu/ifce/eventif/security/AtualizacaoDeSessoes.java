package br.edu.ifce.eventif.security;

import org.springframework.security.core.session.SessionInformation;
import org.springframework.security.core.session.SessionRegistry;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.stereotype.Component;
import org.springframework.transaction.event.TransactionalEventListener;

@Component
public class AtualizacaoDeSessoes {
    private final SessionRegistry sessoes;

    public AtualizacaoDeSessoes(SessionRegistry sessoes) {
        this.sessoes = sessoes;
    }

    @TransactionalEventListener
    public void solicitarNovoLogin(PerfisAlterados alteracao) {
        for (Object principal : sessoes.getAllPrincipals()) {
            if (principal instanceof UserDetails conta && conta.getUsername().equals(alteracao.email())) {
                sessoes.getAllSessions(principal, false).forEach(SessionInformation::expireNow);
            }
        }
    }
}
