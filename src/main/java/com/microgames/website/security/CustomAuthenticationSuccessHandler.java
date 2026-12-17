package com.microgames.website.security;

import java.io.IOException;

import org.springframework.security.core.Authentication;
import org.springframework.security.web.authentication.AuthenticationSuccessHandler;
import org.springframework.security.web.savedrequest.HttpSessionRequestCache;
import org.springframework.security.web.savedrequest.RequestCache;
import org.springframework.security.web.savedrequest.SavedRequest;
import org.springframework.stereotype.Component;

import com.microgames.website.services.LoginAttemptService;

import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

@Component
public class CustomAuthenticationSuccessHandler implements AuthenticationSuccessHandler {

    private final LoginAttemptService loginAttemptService;
    private final RequestCache requestCache = new HttpSessionRequestCache();

    public CustomAuthenticationSuccessHandler(LoginAttemptService loginAttemptService) {
        this.loginAttemptService = loginAttemptService;
    }

    @Override
    public void onAuthenticationSuccess(HttpServletRequest request, HttpServletResponse response,
                                         Authentication authentication) throws IOException, ServletException {

        CustomUserDetails principal = (CustomUserDetails) authentication.getPrincipal();

        loginAttemptService.registerSuccess(principal.getId());
        LastLoginCookie.write(principal.getUsername(), request, response);

        String target = principal.getRegisterStatus() < ProfileCompletionFilter.REGISTER_STATUS_COMPLETE
                ? ProfileCompletionFilter.COMPLETE_PROFILE_PATH
                : "/home";
        // Si venía del juego (su sesión había caducado: GameLaunchController.resume), se le devuelve allí.
        SavedRequest saved = requestCache.getRequest(request, response);
        if (target.equals("/home") && saved != null && isGameResume(saved.getRedirectUrl(), request.getContextPath())) {
            requestCache.removeRequest(request, response);
            response.sendRedirect(saved.getRedirectUrl());
            return;
        }
        response.sendRedirect(request.getContextPath() + target);
    }

    private static boolean isGameResume(String url, String contextPath) {
        try {
            return (contextPath + "/play/resume").equals(java.net.URI.create(url).getPath());
        } catch (IllegalArgumentException e) {
            return false;
        }
    }
}
