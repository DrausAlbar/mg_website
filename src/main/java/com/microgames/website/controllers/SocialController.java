package com.microgames.website.controllers;

import java.nio.charset.StandardCharsets;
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
import org.springframework.web.util.UriUtils;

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

    /** Página social: lista de amigos a la derecha y, si se elige uno (?u=usuario), su ficha y el chat en el centro. */
    @GetMapping
    public String social(@AuthenticationPrincipal CustomUserDetails principal,
                         @RequestParam(name = "u", required = false) String selected,
                         Model model, RedirectAttributes flash) {
        Long me = principal.getId();
        var unread = messageService.unreadBySender(me);
        if (selected != null && !selected.isBlank()) {
            try {
                model.addAttribute("selected", friendshipService.friend(me, selected, unread));
            } catch (SocialException e) {
                flash.addFlashAttribute("socialError", e.getMessage());
                return "redirect:/social";
            }
        }
        model.addAttribute("overview", friendshipService.overview(me, unread));
        model.addAttribute("maxLength", DirectMessage.MAX_LENGTH);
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

    /** Dirección antigua del chat: ahora el chat está dentro de la página social. */
    @GetMapping("/chat/{username}")
    public String chat(@PathVariable String username) {
        return "redirect:/social?u=" + UriUtils.encodeQueryParam(username, StandardCharsets.UTF_8);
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
