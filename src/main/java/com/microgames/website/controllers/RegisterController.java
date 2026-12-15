package com.microgames.website.controllers;

import java.util.List;

import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PostMapping;

import jakarta.validation.Valid;

import com.microgames.website.dto.RegisterDTO;
import com.microgames.website.security.CustomUserDetails;
import com.microgames.website.services.UserRegistrationService;

@Controller
public class RegisterController {

    private final UserRegistrationService registrationService;

    public RegisterController(UserRegistrationService registrationService) {
        this.registrationService = registrationService;
    }

    @GetMapping("/register")
    public String showForm(@AuthenticationPrincipal CustomUserDetails principal, Model model) {
        if (principal != null) {
            return "redirect:/home";
        }
        model.addAttribute("registerDTO", new RegisterDTO());
        return "register";
    }

    @PostMapping("/register")
    public String register(@Valid @ModelAttribute RegisterDTO registerDTO,
                            BindingResult bindingResult,
                            @AuthenticationPrincipal CustomUserDetails principal,
                            Model model) {

        if (principal != null) {
            return "redirect:/home";
        }
        if (bindingResult.hasErrors()) {
            return "register";
        }

        var errors = registrationService.validate(registerDTO);
        if (!errors.isEmpty()) {
            model.addAttribute("errors", errors);
            return "register";
        }

        try {
            registrationService.registerUser(registerDTO);
        } catch (DataIntegrityViolationException e) {
            model.addAttribute("errors", List.of("Ese correo ya está registrado."));
            return "register";
        }
        return "redirect:/login?registered";
    }
}
