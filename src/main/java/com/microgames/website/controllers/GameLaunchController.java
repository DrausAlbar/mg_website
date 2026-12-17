package com.microgames.website.controllers;

import java.net.URI;
import java.net.URISyntaxException;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;

import jakarta.servlet.http.HttpServletRequest;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.GetMapping;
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
     * Vuelta al juego cuando allí ha caducado la sesión: el juego manda aquí a quien entra en una página sin sesión,
     * con la página en next. Si la web tiene sesión (o le recuerda con "Recordarme"), se emite un token nuevo y se le
     * devuelve a esa página sin pasar por el login; si no, Spring le pide iniciar sesión y después vuelve aquí
     * (CustomAuthenticationSuccessHandler). Es un GET porque llega por una redirección: solo puede entrar en el juego
     * con su propia cuenta.
     */
    @GetMapping("/play/resume")
    public String resume(@AuthenticationPrincipal CustomUserDetails principal,
                         @RequestParam(name = "next", required = false) String next,
                         HttpServletRequest request) {
        String authority = principal.getAuthorityName() != null ? principal.getAuthorityName() : "ROLE_USER";
        String token = gameLaunchService.issueToken(principal.getId(), authority);
        String target = safeGamePath(next);
        return "redirect:" + publicGameUrl(request) + "/sso?token=" + token
                + (target != null ? "&next=" + URLEncoder.encode(target, StandardCharsets.UTF_8) : "");
    }

    /** Solo rutas del juego (el juego vuelve a comprobarlo en SsoController). */
    static String safeGamePath(String next) {
        if (next == null || next.length() > 500 || !next.startsWith("/") || next.startsWith("//")
                || next.contains("\\") || next.contains("\r") || next.contains("\n")) {
            return null;
        }
        return next;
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
