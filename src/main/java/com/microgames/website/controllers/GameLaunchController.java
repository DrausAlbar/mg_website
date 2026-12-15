package com.microgames.website.controllers;

import java.net.URI;
import java.net.URISyntaxException;

import jakarta.servlet.http.HttpServletRequest;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;

import com.microgames.website.security.CustomUserDetails;
import com.microgames.website.services.GameLaunchService;

@Controller
public class GameLaunchController {

    private final GameLaunchService gameLaunchService;
    private final String gameUrl;
    private final int gamePublicPort;

    public GameLaunchController(GameLaunchService gameLaunchService,
                                @Value("${game.url}") String gameUrl,
                                @Value("${game.public-port:0}") int gamePublicPort) {
        this.gameLaunchService = gameLaunchService;
        this.gameUrl = gameUrl;
        this.gamePublicPort = gamePublicPort;
    }

    /**
     * Requiere sesión (SecurityConfig: anyRequest().authenticated()) y token CSRF (formulario POST).
     * game: invitación desde el chat; el juego intenta unir al jugador a esa partida al entrar.
     */
    @PostMapping("/play")
    public String play(@AuthenticationPrincipal CustomUserDetails principal,
                       @RequestParam(name = "game", required = false) Long game,
                       HttpServletRequest request) {
        String authority = principal.getAuthorityName() != null ? principal.getAuthorityName() : "ROLE_USER";
        String token = gameLaunchService.issueToken(principal.getId(), authority);
        // El juego (Fallen Empire, SsoController) espera GET /sso?token=...
        return "redirect:" + publicGameUrl(request) + "/sso?token=" + token + (game != null ? "&join=" + game : "");
    }

    /**
     * Si game.url apunta a localhost (el valor por defecto en local) y el usuario entra desde otra máquina, localhost
     * sería SU equipo: se usa el host con el que llegó la petición y la ruta del juego, con el puerto público (el que
     * reenvía el router, GAME_PUBLIC_PORT) si se configura. En producción basta con configurar GAME_URL.
     */
    private String publicGameUrl(HttpServletRequest request) {
        try {
            URI uri = new URI(gameUrl);
            String requestHost = request.getServerName();
            if (!isLocal(uri.getHost()) || requestHost == null || isLocal(requestHost)) {
                return gameUrl;
            }
            int port = gamePublicPort > 0 ? gamePublicPort : uri.getPort();
            return new URI(uri.getScheme(), uri.getUserInfo(), requestHost, port, uri.getPath(),
                    uri.getQuery(), uri.getFragment()).toString();
        } catch (URISyntaxException e) {
            return gameUrl;
        }
    }

    private static boolean isLocal(String host) {
        return host != null && (host.equalsIgnoreCase("localhost") || host.equals("127.0.0.1")
                || host.equals("[::1]") || host.equals("::1"));
    }
}
