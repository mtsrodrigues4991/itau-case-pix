package com.itau.pix.auth;

import java.util.List;

/**
 * Resposta do login. {@code contas} lista as contas de que o usuario e dono: e nelas que ele pode
 * incluir chaves, e so as chaves delas ele enxerga.
 */
public record LoginResponse(String token,
                            String tipo,
                            long expiraEmSegundos,
                            String usuario,
                            List<ContaRef> contas) {
}
