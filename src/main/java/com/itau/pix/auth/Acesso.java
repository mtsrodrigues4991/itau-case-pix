package com.itau.pix.auth;

import java.util.Collection;
import java.util.List;
import java.util.Set;

/**
 * Quem esta chamando a API e de quais contas ele e dono.
 * Com o login desligado o acesso e {@link #livre()}: nenhuma checagem de dono.
 */
public final class Acesso {

    private static final Acesso LIVRE = new Acesso(null, null);

    private final String usuario;
    private final Set<ContaRef> contas;

    private Acesso(String usuario, Set<ContaRef> contas) {
        this.usuario = usuario;
        this.contas = contas;
    }

    public static Acesso livre() {
        return LIVRE;
    }

    public static Acesso doUsuario(String usuario, Collection<ContaRef> contas) {
        return new Acesso(usuario, Set.copyOf(contas));
    }

    /** {@code true} quando o login esta ligado e o acesso se limita as contas do usuario. */
    public boolean restrito() {
        return contas != null;
    }

    public boolean ehDono(String numeroAgencia, String numeroConta) {
        return !restrito() || contas.contains(new ContaRef(numeroAgencia, numeroConta));
    }

    public String usuario() {
        return usuario;
    }

    /** Contas do usuario, em ordem estavel. So faz sentido quando {@link #restrito()}. */
    public List<ContaRef> contas() {
        return contas == null ? List.of() : contas.stream()
                .sorted((a, b) -> a.compacta().compareTo(b.compacta()))
                .toList();
    }
}
