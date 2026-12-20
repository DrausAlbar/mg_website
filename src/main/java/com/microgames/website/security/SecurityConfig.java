package com.microgames.website.security;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.authentication.CredentialsExpiredException;
import org.springframework.security.authentication.DisabledException;
import org.springframework.security.authentication.LockedException;
import org.springframework.security.authentication.ProviderManager;
import org.springframework.security.authentication.RememberMeAuthenticationProvider;
import org.springframework.security.authentication.dao.DaoAuthenticationProvider;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.UsernamePasswordAuthenticationFilter;
import org.springframework.security.web.authentication.rememberme.PersistentTokenBasedRememberMeServices;
import org.springframework.security.web.authentication.rememberme.RememberMeAuthenticationFilter;

import com.microgames.website.repository.UserDataRepository;
import com.microgames.website.services.LoginRateLimiter;
import com.microgames.website.services.PresenceService;

@Configuration
@EnableWebSecurity
public class SecurityConfig {

    private final CustomAuthenticationSuccessHandler successHandler;
    private final CustomAuthenticationFailureHandler failureHandler;
    private final CustomUserDetailsService userDetailsService;
    private final UserDataRepository userDataRepository;
    private final LoginRateLimiter loginRateLimiter;
    private final RememberMeConfig rememberMeConfig;
    private final PersistentTokenBasedRememberMeServices rememberMeServices;
    private final PresenceService presenceService;

    public SecurityConfig(CustomAuthenticationSuccessHandler successHandler,
                          CustomAuthenticationFailureHandler failureHandler,
                          CustomUserDetailsService userDetailsService,
                          UserDataRepository userDataRepository,
                          LoginRateLimiter loginRateLimiter,
                          RememberMeConfig rememberMeConfig,
                          PersistentTokenBasedRememberMeServices rememberMeServices,
                          PresenceService presenceService) {
        this.successHandler = successHandler;
        this.failureHandler = failureHandler;
        this.userDetailsService = userDetailsService;
        this.userDataRepository = userDataRepository;
        this.loginRateLimiter = loginRateLimiter;
        this.rememberMeConfig = rememberMeConfig;
        this.rememberMeServices = rememberMeServices;
        this.presenceService = presenceService;
    }

    @Bean
    public PasswordEncoder passwordEncoder() {
        return new BCryptPasswordEncoder();
    }

    /**
     * Antes de comprobar la contraseña solo se mira el bloqueo temporal (para frenar la fuerza bruta).
     * El baneo se comprueba después: así "cuenta suspendida" solo lo ve quien conoce la contraseña
     * y no sirve para averiguar qué correos están registrados.
     */
    private DaoAuthenticationProvider authenticationProvider() {
        DaoAuthenticationProvider provider = new DaoAuthenticationProvider(userDetailsService);
        provider.setPasswordEncoder(passwordEncoder());
        provider.setPreAuthenticationChecks(user -> {
            if (!user.isAccountNonLocked()) {
                throw new LockedException("Cuenta bloqueada temporalmente");
            }
        });
        provider.setPostAuthenticationChecks(user -> {
            if (!user.isEnabled()) {
                throw new DisabledException("Cuenta suspendida");
            }
            if (!user.isCredentialsNonExpired()) {
                throw new CredentialsExpiredException("Credenciales caducadas");
            }
        });
        return provider;
    }

    @Bean
    public SecurityFilterChain filterChain(HttpSecurity http) throws Exception {
        http
            // Al fijar el AuthenticationManager a mano hay que incluir también el proveedor de "recordarme".
            .authenticationManager(new ProviderManager(
                    authenticationProvider(),
                    new RememberMeAuthenticationProvider(rememberMeConfig.getKey())))
            .authorizeHttpRequests(auth -> auth
                .requestMatchers(
                    "/",
                    "/home",
                    "/news/**",
                    "/login",
                    "/register",
                    "/forgot-password",
                    "/forgot-password/**",
                    "/error",
                    "/css/**",
                    "/js/**",
                    "/images/**",
                    "/favicon.ico"
                ).permitAll()
                // Herramienta de administración: solo el personal
                .requestMatchers("/admin/**").hasAnyAuthority(StaffRoles.MASTER, StaffRoles.MODERATOR)
                .anyRequest().authenticated()
            )
            .formLogin(form -> form
                .loginPage("/login")
                .usernameParameter("email")
                .passwordParameter("password")
                .successHandler(successHandler)
                .failureHandler(failureHandler)
                .permitAll()
            )
            .rememberMe(remember -> remember
                .rememberMeServices(rememberMeServices)
                .key(rememberMeConfig.getKey())
            )
            .logout(logout -> logout
                .logoutUrl("/logout")
                .logoutSuccessUrl("/")
                // Al cerrar sesión deja de aparecer como conectado a sus amigos.
                .addLogoutHandler((request, response, authentication) -> {
                    if (authentication != null && authentication.getPrincipal() instanceof CustomUserDetails user) {
                        presenceService.markOffline(user.getId());
                    }
                })
                .permitAll()
            )
            .addFilterBefore(new LoginRateLimitFilter(loginRateLimiter), UsernamePasswordAuthenticationFilter.class)
            // Después de RememberMeAuthenticationFilter: así también ven a los usuarios entrados por "recordarme".
            .addFilterAfter(new AccountStatusFilter(userDataRepository), RememberMeAuthenticationFilter.class)
            .addFilterAfter(new ProfileCompletionFilter(), AccountStatusFilter.class)
            .addFilterAfter(new PresenceFilter(presenceService), ProfileCompletionFilter.class);

        return http.build();
    }
}
