package com.itau.pix.auth;

import org.springframework.boot.context.properties.ConfigurationProperties;

import java.time.Duration;

/**
 * Configuracao do login (prefixo {@code pix.auth}), toda vinda de variavel de ambiente.
 *
 * @param enabled   liga o login e o dono por recurso. Com {@code false} a API volta a ser aberta, como antes do login.
 * @param jwtSecret segredo HMAC do JWT (HS256), com pelo menos 32 bytes.
 * @param jwtTtl    validade do token.
 */
@ConfigurationProperties("pix.auth")
public record PixAuthProperties(boolean enabled, String jwtSecret, Duration jwtTtl) {
}
