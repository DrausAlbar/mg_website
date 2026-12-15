package com.microgames.website.security;

import java.io.IOException;

import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.filter.OncePerRequestFilter;

import com.microgames.website.services.PresenceService;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

/** Marca como activo (online) al usuario en cada petición con sesión. Solo toca memoria, no la BD. */
public class PresenceFilter extends OncePerRequestFilter {

    private final PresenceService presenceService;

    public PresenceFilter(PresenceService presenceService) {
        this.presenceService = presenceService;
    }

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain filterChain)
            throws ServletException, IOException {

        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        if (auth != null && auth.getPrincipal() instanceof CustomUserDetails principal) {
            presenceService.touch(principal.getId());
        }
        filterChain.doFilter(request, response);
    }
}
