package com.microgames.website.controllers;

import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.CookieValue;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestParam;

import com.microgames.website.repository.DashboardRepository;
import com.microgames.website.security.CustomUserDetails;
import com.microgames.website.security.LastLoginCookie;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

@Controller
public class ControllerWeb {

    private final DashboardRepository newsRepository;

    public ControllerWeb(DashboardRepository newsRepository) {
        this.newsRepository = newsRepository;
    }

    /** Portada provisional: solo enlaces a login y registro. */
    @GetMapping("/")
    public String landing(@AuthenticationPrincipal CustomUserDetails principal) {
        return principal != null ? "redirect:/home" : "landing";
    }

    /** Inicio: botón de jugar arriba y las últimas noticias (tabla web_dashboard). */
    @GetMapping("/home")
    public String index(Model model) {
        model.addAttribute("news", newsRepository.findTop10ByOrderByDatepublishedDesc());
        return "index";
    }

    /**
     * Rellena el correo con el último usuario que entró desde este navegador.
     * /login?forget borra ese recuerdo ("¿No eres tú?").
     */
    @GetMapping("/login")
    public String login(@AuthenticationPrincipal CustomUserDetails principal,
                        @CookieValue(name = LastLoginCookie.NAME, required = false) String lastEmailCookie,
                        @RequestParam(name = "forget", required = false) String forget,
                        HttpServletRequest request,
                        HttpServletResponse response,
                        Model model) {
        if (principal != null) {
            return "redirect:/home";
        }
        if (forget != null) {
            LastLoginCookie.clear(request, response);
            return "redirect:/login";
        }
        model.addAttribute("lastEmail", LastLoginCookie.decode(lastEmailCookie));
        return "login";
    }

}
