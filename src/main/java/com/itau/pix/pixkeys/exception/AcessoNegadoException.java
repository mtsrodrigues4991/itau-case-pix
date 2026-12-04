package com.itau.pix.pixkeys.exception;

/** O usuario logado tentou usar uma conta que nao e dele. Vira HTTP 403. */
public class AcessoNegadoException extends RuntimeException {

    public AcessoNegadoException(String mensagem) {
        super(mensagem);
    }
}
