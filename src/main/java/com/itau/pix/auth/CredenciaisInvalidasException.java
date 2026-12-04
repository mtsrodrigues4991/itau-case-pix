package com.itau.pix.auth;

/** Usuario inexistente ou senha errada. Vira HTTP 401, sem dizer qual dos dois. */
public class CredenciaisInvalidasException extends RuntimeException {

    public CredenciaisInvalidasException() {
        super("Usuario ou senha invalidos");
    }
}
