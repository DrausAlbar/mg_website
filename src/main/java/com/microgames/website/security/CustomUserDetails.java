package com.microgames.website.security;

import java.io.Serial;
import java.io.Serializable;
import java.time.Instant;
import java.time.LocalDateTime;
import java.util.Collection;
import java.util.List;

import org.springframework.security.core.CredentialsContainer;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.userdetails.UserDetails;

import com.microgames.website.entities.UserData;
import com.microgames.website.util.ProfileOptions;

/**
 * Copia ligera y serializable de los datos del usuario que se guardan en la sesión.
 * No guarda la entidad JPA: así no hay LazyInitializationException ni problemas
 * al serializar la sesión en Tomcat.
 */
public class CustomUserDetails implements UserDetails, CredentialsContainer, Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    private final Long id;
    private final String email;
    /** Nombre de usuario del perfil; null si aún no lo ha elegido. */
    private final String profileUsername;
    private String passwordHash;
    private final String authorityName;
    private final int registerStatus;
    private final LocalDateTime lockedUntil;
    private final boolean banned;
    private final boolean securityQuestionSet;
    private final int avatarImg;
    private final int theme;
    /** Cuándo se cargaron estos datos (inicio de sesión): si la contraseña cambia después, la sesión se cierra. */
    private final Instant loadedAt = Instant.now();

    public CustomUserDetails(UserData userData) {
        this.id = userData.getId();
        this.email = userData.getEmail();
        this.profileUsername = userData.getUserProfile() != null ? userData.getUserProfile().getUsername() : null;
        this.passwordHash = userData.getUserSecurity() != null ? userData.getUserSecurity().getPasswordHash() : null;
        this.authorityName = userData.getUserAuthority() != null && userData.getUserAuthority().getAuthority() != null
                ? userData.getUserAuthority().getAuthority().getAuthName()
                : null;
        this.registerStatus = userData.getRegisterStatus();
        this.lockedUntil = userData.getLockedUntil();
        this.banned = userData.isBanned();
        this.securityQuestionSet = userData.getUserSecurity() != null && userData.getUserSecurity().hasSecurityQuestion();
        this.avatarImg = userData.getUserProfile() != null ? userData.getUserProfile().getAvatarImg() : ProfileOptions.DEFAULT_ID;
        this.theme = userData.getUserProfile() != null ? userData.getUserProfile().getTheme() : ProfileOptions.DEFAULT_ID;
    }

    /** Clase de Font Awesome del avatar elegido. */
    public String getAvatarIcon() {
        return ProfileOptions.avatarIcon(avatarImg);
    }

    /** Color de acento del tema elegido. */
    public String getThemeAccent() {
        return ProfileOptions.theme(theme).accent();
    }

    /** Color de fondo del tema elegido. */
    public String getThemeBase() {
        return ProfileOptions.theme(theme).base();
    }

    public Instant getLoadedAt() {
        return loadedAt;
    }

    /** Si ya configuró la pregunta de seguridad (para recordárselo en la portada). */
    public boolean isSecurityQuestionSet() {
        return securityQuestionSet;
    }

    public Long getId() {
        return id;
    }

    /** Nombre que se muestra en la web: el de usuario, o el correo si aún no tiene. */
    public String getDisplayName() {
        return profileUsername != null ? profileUsername : email;
    }

    public int getRegisterStatus() {
        return registerStatus;
    }

    /** Rol principal del usuario (p. ej. ROLE_USER), o null si no tiene. */
    public String getAuthorityName() {
        return authorityName;
    }

    @Override
    public Collection<? extends GrantedAuthority> getAuthorities() {
        return authorityName == null ? List.of() : List.of(new SimpleGrantedAuthority(authorityName));
    }

    @Override
    public String getPassword() {
        return passwordHash;
    }

    @Override
    public String getUsername() {
        return email;
    }

    @Override
    public boolean isAccountNonExpired() {
        return true;
    }

    @Override
    public boolean isAccountNonLocked() {
        return lockedUntil == null || !lockedUntil.isAfter(LocalDateTime.now());
    }

    @Override
    public boolean isCredentialsNonExpired() {
        return true;
    }

    @Override
    public boolean isEnabled() {
        return !banned;
    }

    /** Tras autenticar, el hash de la contraseña no se queda en la sesión. */
    @Override
    public void eraseCredentials() {
        this.passwordHash = null;
    }
}
