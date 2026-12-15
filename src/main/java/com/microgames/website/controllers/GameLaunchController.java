package com.microgames.website.controllers;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.PostMapping;

import com.microgames.website.security.CustomUserDetails;
import com.microgames.website.services.GameLaunchService;

@Controller
public class GameLaunchController {

    private final GameLaunchService gameLaunchService;
    private final String gameUrl;

    public GameLaunchController(GameLaunchService gameLaunchService,
                                @Value("${game.url}") String gameUrl) {
        this.gameLaunchService = gameLaunchService;
        this.gameUrl = gameUrl;
    }

    /** Requiere sesión (SecurityConfig: anyRequest().authenticated()) y token CSRF (formulario POST). */
    @PostMapping("/play")
    public String play(@AuthenticationPrincipal CustomUserDetails principal) {
        String authority = principal.getAuthorityName() != null ? principal.getAuthorityName() : "ROLE_USER";
        String token = gameLaunchService.issueToken(principal.getId(), authority);
        // El juego (Fallen Empire, SsoController) espera GET /sso?token=...
        return "redirect:" + gameUrl + "/sso?token=" + token;
    }
}
