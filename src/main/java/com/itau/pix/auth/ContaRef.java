package com.itau.pix.auth;

import com.itau.pix.pixkeys.domain.Account;

/** Referencia a uma conta (agencia + conta), como aparece no login e na claim {@code contas} do JWT. */
public record ContaRef(String numeroAgencia, String numeroConta) {

    public static ContaRef of(Account conta) {
        return new ContaRef(conta.getNumeroAgencia(), conta.getNumeroConta());
    }

    /** Forma compacta usada na claim do JWT: {@code 1234/12345678}. */
    public String compacta() {
        return numeroAgencia + "/" + numeroConta;
    }
}
