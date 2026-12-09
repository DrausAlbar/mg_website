package com.microgames.website.entities;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

/**
 * Token de un solo uso para entrar en Fallen Empire sin volver a iniciar
 * sesión.
 * Se guarda solo el hash. La caducidad va en segundos epoch (BIGINT) para que
 * ambas
 * aplicaciones comparen sin problemas de zona horaria. La app del juego lee
 * esta tabla
 * con SQL directo: no cambies los nombres de columna sin actualizar SsoService.
 */
@Entity
@Table(name = "login_token")
public class LoginToken {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "token_hash", nullable = false, unique = true, length = 64)
    private String tokenHash;

    @Column(name = "user_id", nullable = false)
    private Long userId;

    @Column(name = "username", nullable = false, length = 64)
    private String username;

    @Column(name = "expires_at_epoch", nullable = false)
    private long expiresAtEpoch;

    @Column(name = "used", nullable = false)
    private boolean used = false;

    @Column(name = "authority_name", length = 64)
    private String authorityName;

    public String getAuthorityName() {
        return authorityName;
    }

    public void setAuthorityName(String authorityName) {
        this.authorityName = authorityName;
    }

    public Long getId() {
        return id;
    }

    public String getTokenHash() {
        return tokenHash;
    }

    public void setTokenHash(String tokenHash) {
        this.tokenHash = tokenHash;
    }

    public Long getUserId() {
        return userId;
    }

    public void setUserId(Long userId) {
        this.userId = userId;
    }

    public String getUsername() {
        return username;
    }

    public void setUsername(String username) {
        this.username = username;
    }

    public long getExpiresAtEpoch() {
        return expiresAtEpoch;
    }

    public void setExpiresAtEpoch(long expiresAtEpoch) {
        this.expiresAtEpoch = expiresAtEpoch;
    }

    public boolean isUsed() {
        return used;
    }

    public void setUsed(boolean used) {
        this.used = used;
    }
}
