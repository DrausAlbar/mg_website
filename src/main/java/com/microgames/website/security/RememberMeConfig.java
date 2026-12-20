package com.microgames.website.security;

import java.util.UUID;

import javax.sql.DataSource;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.authentication.DisabledException;
import org.springframework.security.web.authentication.rememberme.JdbcTokenRepositoryImpl;
import org.springframework.security.web.authentication.rememberme.PersistentTokenBasedRememberMeServices;
import org.springframework.security.web.authentication.rememberme.PersistentTokenRepository;

/**
 * "Recordarme" con tokens guardados en la tabla persistent_logins (no en la cookie):
 * cada sesión recordada se puede revocar y el robo de cookie se detecta.
 */
@Configuration
public class RememberMeConfig {

    /** Nombre por defecto; en desarrollo se cambia (mg.remember-me.cookie-name) para no pisar la cookie de los Tomcat. */
    public static final String COOKIE_NAME = "MG_REMEMBER";
    public static final String PARAMETER = "remember-me";
    private static final int VALIDITY_SECONDS = 30 * 24 * 60 * 60; // 30 días

    /**
     * Clave que liga el token de autenticación con su proveedor. Con tokens persistentes
     * no protege la cookie (eso lo hace la BD), así que basta con una aleatoria por arranque.
     */
    private final String key = UUID.randomUUID().toString();

    public String getKey() {
        return key;
    }

    @Bean
    public PersistentTokenRepository persistentTokenRepository(DataSource dataSource) {
        JdbcTokenRepositoryImpl repository = new JdbcTokenRepositoryImpl();
        repository.setDataSource(dataSource);
        // Esquema estándar de Spring Security, pero con username de 100 (como user_data.email).
        repository.getJdbcTemplate().execute("""
                CREATE TABLE IF NOT EXISTS persistent_logins (
                    username  VARCHAR(100) NOT NULL,
                    series    VARCHAR(64)  PRIMARY KEY,
                    token     VARCHAR(64)  NOT NULL,
                    last_used TIMESTAMP    NOT NULL
                )""");
        return repository;
    }

    @Bean
    public PersistentTokenBasedRememberMeServices rememberMeServices(CustomUserDetailsService userDetailsService,
                                                                     PersistentTokenRepository tokenRepository,
                                                                     @Value("${mg.remember-me.cookie-name:" + COOKIE_NAME + "}") String cookieName) {
        PersistentTokenBasedRememberMeServices services =
                new PersistentTokenBasedRememberMeServices(key, userDetailsService, tokenRepository);
        services.setParameter(PARAMETER);
        services.setCookieName(cookieName);
        services.setTokenValiditySeconds(VALIDITY_SECONDS);
        // Solo el baneo invalida el "recordarme". El bloqueo temporal por intentos fallidos no:
        // si no, cualquiera podría cerrar la sesión de otro fallando su contraseña 5 veces.
        services.setUserDetailsChecker(user -> {
            if (!user.isEnabled()) {
                throw new DisabledException("Cuenta suspendida");
            }
        });
        return services;
    }
}
