package com.microgames.website.controllers;

import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;

import com.microgames.website.security.CustomUserDetails;
import com.microgames.website.services.AccountException;
import com.microgames.website.services.PasswordRecoveryService;
import com.microgames.website.services.PasswordRecoveryService.Challenge;
import com.microgames.website.util.PasswordPolicy;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpSession;

/** "¿Olvidaste tu contraseña?": correo → pregunta de seguridad → contraseña nueva. */
@Controller
@RequestMapping("/forgot-password")
public class PasswordRecoveryController {

    private static final String SESSION_KEY = PasswordRecoveryController.class.getName() + ".challenge";

    private final PasswordRecoveryService recoveryService;

    public PasswordRecoveryController(PasswordRecoveryService recoveryService) {
        this.recoveryService = recoveryService;
    }

    @GetMapping
    public String emailForm(@AuthenticationPrincipal CustomUserDetails principal) {
        return principal != null ? "redirect:/home" : "forgot-password";
    }

    @PostMapping
    public String submitEmail(@RequestParam(defaultValue = "") String email,
                              HttpServletRequest request, HttpSession session, Model model) {
        try {
            session.setAttribute(SESSION_KEY, recoveryService.start(email, request));
            return "redirect:/forgot-password/answer";
        } catch (AccountException e) {
            model.addAttribute("errors", e.getMessages());
            model.addAttribute("email", email);
            return "forgot-password";
        }
    }

    @GetMapping("/answer")
    public String answerForm(HttpSession session, Model model) {
        Challenge challenge = (Challenge) session.getAttribute(SESSION_KEY);
        if (challenge == null) {
            return "redirect:/forgot-password";
        }
        return showAnswerForm(challenge, model);
    }

    @PostMapping("/answer")
    public String submitAnswer(@RequestParam(defaultValue = "") String answer,
                               @RequestParam(defaultValue = "") String password,
                               @RequestParam(defaultValue = "") String confirmPassword,
                               HttpServletRequest request, HttpSession session, Model model) {
        Challenge challenge = (Challenge) session.getAttribute(SESSION_KEY);
        if (challenge == null) {
            return "redirect:/forgot-password";
        }
        try {
            recoveryService.complete(challenge.email(), answer, password, confirmPassword, request);
        } catch (AccountException e) {
            model.addAttribute("errors", e.getMessages());
            return showAnswerForm(challenge, model);
        }
        session.removeAttribute(SESSION_KEY);
        return "redirect:/login?reset";
    }

    private static String showAnswerForm(Challenge challenge, Model model) {
        model.addAttribute("email", challenge.email());
        model.addAttribute("question", challenge.question());
        model.addAttribute("minPassword", PasswordPolicy.MIN_LENGTH);
        model.addAttribute("maxPassword", PasswordPolicy.MAX_LENGTH);
        return "forgot-password-answer";
    }
}
