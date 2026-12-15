package com.microgames.website.controllers;

import java.util.ArrayList;
import java.util.List;

import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.web.authentication.rememberme.PersistentTokenRepository;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.validation.FieldError;
import org.springframework.validation.ObjectError;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import com.microgames.website.dto.ProfileForm;
import com.microgames.website.security.AuthenticationRefresher;
import com.microgames.website.security.CustomUserDetails;
import com.microgames.website.services.AccountException;
import com.microgames.website.services.AccountSecurityService;
import com.microgames.website.services.ProfileService;
import com.microgames.website.services.SecurityAuditService;
import com.microgames.website.util.ProfileOptions;
import com.microgames.website.util.SecurityQuestions;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.validation.Valid;

/** Menú de usuario: "Mi perfil" y "Seguridad". */
@Controller
@RequestMapping("/account")
public class AccountController {

    private final AccountSecurityService accountSecurityService;
    private final ProfileService profileService;
    private final SecurityAuditService auditService;
    private final AuthenticationRefresher authenticationRefresher;
    private final PersistentTokenRepository rememberMeTokens;

    public AccountController(AccountSecurityService accountSecurityService,
                             ProfileService profileService,
                             SecurityAuditService auditService,
                             AuthenticationRefresher authenticationRefresher,
                             PersistentTokenRepository rememberMeTokens) {
        this.accountSecurityService = accountSecurityService;
        this.profileService = profileService;
        this.auditService = auditService;
        this.authenticationRefresher = authenticationRefresher;
        this.rememberMeTokens = rememberMeTokens;
    }

    @GetMapping
    public String account() {
        return "redirect:/account/profile";
    }

    // ---------- Mi perfil ----------

    @GetMapping("/profile")
    public String profile(@AuthenticationPrincipal CustomUserDetails principal, Model model) {
        if (!model.containsAttribute("profileForm")) {
            model.addAttribute("profileForm", profileService.load(principal.getId()));
        }
        addProfileOptions(principal, model);
        return "account-profile";
    }

    @PostMapping("/profile")
    public String saveProfile(@AuthenticationPrincipal CustomUserDetails principal,
                              @Valid @ModelAttribute("profileForm") ProfileForm form,
                              BindingResult result,
                              HttpServletRequest request,
                              HttpServletResponse response,
                              Model model,
                              RedirectAttributes flash) {
        List<String> errors = new ArrayList<>();
        for (ObjectError error : result.getAllErrors()) {
            // Fecha mal escrita o número no válido: mensaje propio en vez del técnico de Spring.
            if (error instanceof FieldError fe && fe.isBindingFailure()) {
                errors.add("birthDate".equals(fe.getField()) ? "La fecha de nacimiento no es válida."
                        : "Revisa el campo " + fe.getField() + ".");
            } else {
                errors.add(error.getDefaultMessage());
            }
        }
        if (errors.isEmpty()) {
            errors.addAll(profileService.validate(form));
        }
        if (!errors.isEmpty()) {
            model.addAttribute("accountErrors", errors);
            addProfileOptions(principal, model);
            return "account-profile";
        }
        profileService.update(principal.getId(), form);
        // Recarga la sesión: la cabecera muestra el avatar y el color nuevos.
        authenticationRefresher.refresh(principal.getUsername(), request, response);
        flash.addFlashAttribute("accountMessage", "Perfil guardado.");
        return "redirect:/account/profile";
    }

    private void addProfileOptions(CustomUserDetails principal, Model model) {
        model.addAttribute("email", profileService.email(principal.getId()));
        model.addAttribute("avatars", ProfileOptions.AVATARS);
        model.addAttribute("themes", ProfileOptions.THEMES);
        model.addAttribute("bioMax", 500);
    }

    // ---------- Seguridad ----------

    @GetMapping("/security")
    public String security(@AuthenticationPrincipal CustomUserDetails principal, Model model) {
        model.addAttribute("currentQuestion", accountSecurityService.currentQuestion(principal.getId()));
        model.addAttribute("questions", SecurityQuestions.QUESTIONS);
        model.addAttribute("events", auditService.recentForUser(principal.getId()));
        return "account-security";
    }

    @PostMapping("/password")
    public String changePassword(@AuthenticationPrincipal CustomUserDetails principal,
                                 @RequestParam(defaultValue = "") String currentPassword,
                                 @RequestParam(defaultValue = "") String newPassword,
                                 @RequestParam(defaultValue = "") String confirmPassword,
                                 HttpServletRequest request,
                                 HttpServletResponse response,
                                 RedirectAttributes flash) {
        try {
            accountSecurityService.changePassword(principal.getId(), currentPassword, newPassword, confirmPassword, request);
            rememberMeTokens.removeUserTokens(principal.getUsername()); // anula los "recordarme" de todos los equipos
            // La sesión actual se recarga con fecha posterior al cambio, así que sigue abierta;
            // las de otros equipos se cierran (AccountStatusFilter).
            authenticationRefresher.refresh(principal.getUsername(), request, response);
            flash.addFlashAttribute("passwordMessage",
                    "Contraseña cambiada. Se ha cerrado la sesión en tus otros dispositivos.");
        } catch (AccountException e) {
            flash.addFlashAttribute("passwordErrors", e.getMessages());
        }
        return "redirect:/account/security";
    }

    @PostMapping("/security-question")
    public String setSecurityQuestion(@AuthenticationPrincipal CustomUserDetails principal,
                                      @RequestParam(defaultValue = "-1") int question,
                                      @RequestParam(defaultValue = "") String answer,
                                      @RequestParam(defaultValue = "") String currentPassword,
                                      HttpServletRequest request,
                                      HttpServletResponse response,
                                      RedirectAttributes flash) {
        try {
            accountSecurityService.setSecurityQuestion(principal.getId(), question, answer, currentPassword, request);
            // Recarga la sesión para que deje de mostrarse el aviso de "configura tu pregunta".
            authenticationRefresher.refresh(principal.getUsername(), request, response);
            flash.addFlashAttribute("questionMessage", "Pregunta de seguridad guardada.");
        } catch (AccountException e) {
            flash.addFlashAttribute("questionErrors", e.getMessages());
        }
        return "redirect:/account/security";
    }
}
