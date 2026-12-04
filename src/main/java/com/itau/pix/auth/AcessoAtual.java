package com.itau.pix.auth;

import com.itau.pix.pixkeys.repository.AccountRepository;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Component;

/**
 * Resolve o {@link Acesso} da requisicao corrente. O dono das contas e lido do banco a cada requisicao
 * (nao so da claim do token), para que transferir uma conta valha na hora.
 */
@Component
public class AcessoAtual {

    private final PixAuthProperties props;
    private final AccountRepository accountRepository;

    public AcessoAtual(PixAuthProperties props, AccountRepository accountRepository) {
        this.props = props;
        this.accountRepository = accountRepository;
    }

    public Acesso resolver() {
        if (!props.enabled()) {
            return Acesso.livre();
        }
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        if (auth == null || !auth.isAuthenticated()) {
            // nao acontece: o filtro do Spring Security ja respondeu 401
            throw new IllegalStateException("Requisicao sem usuario autenticado");
        }
        String usuario = auth.getName();
        return Acesso.doUsuario(usuario,
                accountRepository.findByDono(usuario).stream().map(ContaRef::of).toList());
    }
}
