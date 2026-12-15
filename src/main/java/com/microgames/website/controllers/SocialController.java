package com.microgames.website.controllers;

import java.util.function.Supplier;

import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import com.microgames.website.entities.DirectMessage;
import com.microgames.website.security.CustomUserDetails;
import com.microgames.website.services.FriendshipService;
import com.microgames.website.services.MessageService;
import com.microgames.website.services.SocialException;

/** Páginas de la sección social: amigos, solicitudes y chat. */
@Controller
@RequestMapping("/social")
public class SocialController {

    private final FriendshipService friendshipService;
    private final MessageService messageService;

    public SocialController(FriendshipService friendshipService, MessageService messageService) {
        this.friendshipService = friendshipService;
        this.messageService = messageService;
    }

    @GetMapping
    public String social(@AuthenticationPrincipal CustomUserDetails principal, Model model) {
        Long me = principal.getId();
        model.addAttribute("overview", friendshipService.overview(me, messageService.unreadBySender(me)));
        return "social";
    }

    @PostMapping("/friends/request")
    public String request(@AuthenticationPrincipal CustomUserDetails principal,
                          @RequestParam(defaultValue = "") String username,
                          RedirectAttributes flash) {
        return run(flash, () -> friendshipService.sendRequest(principal.getId(), username));
    }

    @PostMapping("/friends/{id}/accept")
    public String accept(@AuthenticationPrincipal CustomUserDetails principal, @PathVariable Long id,
                         RedirectAttributes flash) {
        return run(flash, () -> friendshipService.accept(principal.getId(), id));
    }

    @PostMapping("/friends/{id}/reject")
    public String reject(@AuthenticationPrincipal CustomUserDetails principal, @PathVariable Long id,
                         RedirectAttributes flash) {
        return run(flash, () -> friendshipService.reject(principal.getId(), id));
    }

    @PostMapping("/friends/{id}/cancel")
    public String cancel(@AuthenticationPrincipal CustomUserDetails principal, @PathVariable Long id,
                         RedirectAttributes flash) {
        return run(flash, () -> friendshipService.cancel(principal.getId(), id));
    }

    @PostMapping("/friends/remove")
    public String remove(@AuthenticationPrincipal CustomUserDetails principal,
                         @RequestParam(defaultValue = "") String username,
                         RedirectAttributes flash) {
        return run(flash, () -> friendshipService.remove(principal.getId(), username));
    }

    @GetMapping("/chat/{username}")
    public String chat(@AuthenticationPrincipal CustomUserDetails principal, @PathVariable String username,
                       Model model, RedirectAttributes flash) {
        try {
            friendshipService.requireFriend(principal.getId(), username);
        } catch (SocialException e) {
            flash.addFlashAttribute("socialError", e.getMessage());
            return "redirect:/social";
        }
        model.addAttribute("friendUsername", username);
        model.addAttribute("maxLength", DirectMessage.MAX_LENGTH);
        return "chat";
    }

    /** Ejecuta una acción y deja su resultado (o error) como mensaje flash en /social. */
    private static String run(RedirectAttributes flash, Supplier<String> action) {
        try {
            flash.addFlashAttribute("socialMessage", action.get());
        } catch (SocialException e) {
            flash.addFlashAttribute("socialError", e.getMessage());
        } catch (DataIntegrityViolationException e) {
            // Dos solicitudes cruzadas a la vez: la restricción única de la pareja salta.
            flash.addFlashAttribute("socialError", "No se pudo completar la acción. Recarga e inténtalo de nuevo.");
        }
        return "redirect:/social";
    }
}
