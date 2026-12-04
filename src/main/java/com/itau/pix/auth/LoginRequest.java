package com.itau.pix.auth;

import jakarta.validation.constraints.NotBlank;

public record LoginRequest(
        @NotBlank(message = "usuario e obrigatorio") String usuario,
        @NotBlank(message = "senha e obrigatoria") String senha) {
}
