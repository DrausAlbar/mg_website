package com.microgames.website.security;

import java.io.IOException;

import org.springframework.security.authentication.DisabledException;
import org.springframework.security.authentication.LockedException;
import org.springframework.security.core.AuthenticationException;
import org.springframework.security.web.authentication.AuthenticationFailureHandler;
import org.springframework.stereotype.Component;

import com.microgames.website.entities.SecurityEventType;
import com.microgames.website.services.LoginAttemptService;
import com.microgames.website.services.LoginRateLimiter;
import com.microgames.website.services.SecurityAuditService;
import com.microgames.website.util.EmailNormalizer;

import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

@Component
public class CustomAuthenticationFailureHandler implements AuthenticationFailureHandler {

    private final LoginAttemptService loginAttemptService;
    private final LoginRateLimiter loginRateLimiter;
    private final SecurityAuditService auditService;

    public CustomAuthenticationFailureHandler(LoginAttemptService loginAttemptService,
                                              LoginRateLimiter loginRateLimiter,
                                              SecurityAuditService auditService) {
        this.loginAttemptService = loginAttemptService;
        this.loginRateLimiter = loginRateLimiter;
        this.auditService = auditService;
    }

    @Override
    public void onAuthenticationFailure(HttpServletRequest request, HttpServletResponse response,
            AuthenticationException exception) throws IOException, ServletException {

        loginRateLimiter.registerFailure(request.getRemoteAddr());

        String email = EmailNormalizer.normalize(request.getParameter("email"));
        boolean hasEmail = email != null && !email.isBlank();

        String errorCode;
        if (exception instanceof DisabledException) {
            // Solo llega aquí con la contraseña correcta (ver SecurityConfig): no revela si el correo existe.
            errorCode = "banned";
        } else {
            // Credenciales incorrectas y cuenta bloqueada comparten mensaje para no revelar
            // qué correos están registrados.
            errorCode = "bad_credentials";
            if (hasEmail) {
                auditService.record(SecurityEventType.LOGIN_FAILED, null, email, request);
                if (!(exception instanceof LockedException)) {
                    loginAttemptService.registerFailure(email);
                }
            }
        }

        response.sendRedirect(request.getContextPath() + "/login?error=" + errorCode);
    }
}
