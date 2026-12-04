package com.itau.pix.auth;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

/** Usuario que faz login. A senha fica so como hash BCrypt. */
@Entity
@Table(name = "app_user")
public class AppUser {

    @Id
    @Column(name = "usuario", nullable = false, updatable = false, length = 30)
    private String usuario;

    @Column(name = "senha_hash", nullable = false, length = 100)
    private String senhaHash;

    protected AppUser() {
        // exigido pelo JPA
    }

    public AppUser(String usuario, String senhaHash) {
        this.usuario = usuario;
        this.senhaHash = senhaHash;
    }

    public String getUsuario() {
        return usuario;
    }

    public String getSenhaHash() {
        return senhaHash;
    }
}
