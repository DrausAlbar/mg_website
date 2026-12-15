package com.microgames.website.controllers;

import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.ControllerAdvice;
import org.springframework.web.bind.annotation.ModelAttribute;

import com.microgames.website.security.CustomUserDetails;
import com.microgames.website.security.ProfileCompletionFilter;
import com.microgames.website.services.FriendshipService;
import com.microgames.website.services.MessageService;

/**
 * Número que se muestra junto al enlace "Social" de la cabecera:
 * solicitudes de amistad recibidas + mensajes sin leer.
 * Solo para los controladores de páginas que pintan la cabecera con sesión.
 */
@ControllerAdvice(assignableTypes = {ControllerWeb.class, SocialController.class, AccountController.class})
public class SocialModelAdvice {

    private final FriendshipService friendshipService;
    private final MessageService messageService;

    public SocialModelAdvice(FriendshipService friendshipService, MessageService messageService) {
        this.friendshipService = friendshipService;
        this.messageService = messageService;
    }

    @ModelAttribute("socialBadge")
    public long socialBadge(@AuthenticationPrincipal CustomUserDetails principal) {
        if (principal == null || principal.getRegisterStatus() < ProfileCompletionFilter.REGISTER_STATUS_COMPLETE) {
            return 0;
        }
        Long me = principal.getId();
        long unread = messageService.unreadBySender(me).values().stream().mapToLong(Long::longValue).sum();
        return friendshipService.countIncomingPending(me) + unread;
    }
}
