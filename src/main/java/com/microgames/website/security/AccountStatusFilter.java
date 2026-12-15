package com.microgames.website.security;

import java.io.IOException;
import java.util.Optional;

import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.filter.OncePerRequestFilter;

import com.microgames.website.repository.AccountStatus;
import com.microgames.website.repository.UserDataRepository;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;

/**
 * Cierra las sesiones abiertas de usuarios que:
 *  - han sido baneados o borrados;
 *  - han cambiado la contraseña después de iniciar esta sesión (p. ej. con la pregunta de seguridad).
 * Consulta la BD como mucho una vez por minuto y sesión.
 */
public class AccountStatusFilter extends OncePerRequestFilter {

    private static final String LAST_CHECK_ATTR = AccountStatusFilter.class.getName() + ".lastCheck";
    private static final long CHECK_INTERVAL_MS = 60_000;

    private final UserDataRepository userDataRepository;

    public AccountStatusFilter(UserDataRepository userDataRepository) {
        this.userDataRepository = userDataRepository;
    }

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain filterChain)
            throws ServletException, IOException {

        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        HttpSession session = request.getSession(false);

        if (session != null && auth != null && auth.getPrincipal() instanceof CustomUserDetails principal) {
            long now = System.currentTimeMillis();
            Long lastCheck = (Long) session.getAttribute(LAST_CHECK_ATTR);

            if (lastCheck == null || now - lastCheck > CHECK_INTERVAL_MS) {
                String error = problem(principal);
                if (error != null) {
                    SecurityContextHolder.clearContext();
                    session.invalidate();
                    response.sendRedirect(request.getContextPath() + "/login?error=" + error);
                    return;
                }
                session.setAttribute(LAST_CHECK_ATTR, now);
            }
        }

        filterChain.doFilter(request, response);
    }

    /** Código de error para /login, o null si la sesión sigue siendo válida. */
    private String problem(CustomUserDetails principal) {
        Optional<AccountStatus> status = userDataRepository.findAccountStatus(principal.getId());
        if (status.isEmpty() || status.get().banned()) {
            return "banned";
        }
        var changedAt = status.get().passwordChangedAt();
        if (changedAt != null && changedAt.isAfter(principal.getLoadedAt())) {
            return "password_changed";
        }
        return null;
    }
}
