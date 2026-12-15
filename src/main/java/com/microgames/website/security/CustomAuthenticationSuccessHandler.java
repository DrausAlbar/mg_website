package com.microgames.website.security;

import java.io.IOException;

import org.springframework.security.core.Authentication;
import org.springframework.security.web.authentication.AuthenticationSuccessHandler;
import org.springframework.stereotype.Component;

import com.microgames.website.services.LoginAttemptService;

import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

@Component
public class CustomAuthenticationSuccessHandler implements AuthenticationSuccessHandler {

    private final LoginAttemptService loginAttemptService;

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
        response.sendRedirect(request.getContextPath() + target);
    }
}
