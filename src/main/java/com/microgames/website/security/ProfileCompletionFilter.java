package com.microgames.website.security;

import java.io.IOException;
import java.util.Set;

import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.filter.OncePerRequestFilter;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

/**
 * Obliga a completar el perfil antes de usar el resto de la web.
 * No es un @Component: se crea en SecurityConfig para que solo corra dentro de la
 * cadena de Spring Security (y no también como filtro suelto del contenedor).
 */
public class ProfileCompletionFilter extends OncePerRequestFilter {

    public static final int REGISTER_STATUS_COMPLETE = 2;
    public static final String COMPLETE_PROFILE_PATH = "/complete-profile";

    // Rutas permitidas aunque el perfil esté incompleto
    private static final Set<String> ALLOWED_PATHS = Set.of(
            COMPLETE_PROFILE_PATH,
            "/logout",
            "/login",
            "/error",
            "/favicon.ico"
    );

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain filterChain)
            throws ServletException, IOException {

        Authentication auth = SecurityContextHolder.getContext().getAuthentication();

        if (auth != null && auth.isAuthenticated() && auth.getPrincipal() instanceof CustomUserDetails principal) {

            String path = RequestPaths.pathWithinApplication(request);
            boolean profileIncomplete = principal.getRegisterStatus() < REGISTER_STATUS_COMPLETE;

            boolean isAllowedPath = ALLOWED_PATHS.contains(path)
                    || path.startsWith("/css/")
                    || path.startsWith("/js/")
                    || path.startsWith("/images/");

            // Perfil incompleto intentando ir a cualquier ruta no permitida -> forzar a /complete-profile
            if (profileIncomplete && !isAllowedPath) {
                response.sendRedirect(request.getContextPath() + COMPLETE_PROFILE_PATH);
                return;
            }

            // Perfil ya completo intentando entrar a /complete-profile -> sacarlo de ahí
            if (!profileIncomplete && path.equals(COMPLETE_PROFILE_PATH)) {
                response.sendRedirect(request.getContextPath() + "/home");
                return;
            }
        }

        filterChain.doFilter(request, response);
    }
}
