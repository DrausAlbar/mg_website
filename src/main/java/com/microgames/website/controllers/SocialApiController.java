package com.microgames.website.controllers;

import java.util.List;
import java.util.Map;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import com.microgames.website.dto.SocialViews.ChatMessageView;
import com.microgames.website.dto.SocialViews.ChatUpdate;
import com.microgames.website.dto.SocialViews.FriendsUpdate;
import com.microgames.website.dto.SocialViews.InviteGameView;
import com.microgames.website.security.CustomUserDetails;
import com.microgames.website.services.FriendshipService;
import com.microgames.website.services.MessageService;
import com.microgames.website.services.SocialException;

/** API JSON que usan social.js, chat.js y presence.js para refrescar sin recargar la página. */
@RestController
@RequestMapping("/social/api")
public class SocialApiController {

    private final FriendshipService friendshipService;
    private final MessageService messageService;

    public SocialApiController(FriendshipService friendshipService, MessageService messageService) {
        this.friendshipService = friendshipService;
        this.messageService = messageService;
    }

    /** Latido de presencia: PresenceFilter ya marca al usuario como activo en cada petición. */
    @GetMapping("/heartbeat")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void heartbeat() {
    }

    @GetMapping("/friends")
    public FriendsUpdate friends(@AuthenticationPrincipal CustomUserDetails principal) {
        Long me = principal.getId();
        var overview = friendshipService.overview(me, messageService.unreadBySender(me));
        return new FriendsUpdate(overview.friends(), overview.incoming().size());
    }

    @GetMapping("/chat/{username}")
    public ChatUpdate chat(@AuthenticationPrincipal CustomUserDetails principal,
                           @PathVariable String username,
                           @RequestParam(defaultValue = "0") long after) {
        return messageService.conversation(principal.getId(), username, after);
    }

    @PostMapping("/chat/{username}")
    public ChatMessageView send(@AuthenticationPrincipal CustomUserDetails principal,
                                @PathVariable String username,
                                @RequestParam(defaultValue = "") String content) {
        return messageService.send(principal.getId(), username, content);
    }

    /** Partidas de Fallen Empire a las que se puede invitar a ese amigo. */
    @GetMapping("/chat/{username}/games")
    public List<InviteGameView> invitableGames(@AuthenticationPrincipal CustomUserDetails principal,
                                               @PathVariable String username) {
        return messageService.invitableGames(principal.getId(), username);
    }

    /** Invita al amigo a una partida (un mensaje con un botón para unirse). */
    @PostMapping("/chat/{username}/invite")
    public ChatMessageView invite(@AuthenticationPrincipal CustomUserDetails principal,
                                  @PathVariable String username,
                                  @RequestParam long game) {
        return messageService.invite(principal.getId(), username, game);
    }

    /** Borra (oculta) un mensaje de la conversación solo para quien lo pide. */
    @PostMapping("/chat/{username}/messages/{id}/hide")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void hide(@AuthenticationPrincipal CustomUserDetails principal,
                     @PathVariable String username, @PathVariable long id) {
        messageService.hide(principal.getId(), username, id);
    }

    @ExceptionHandler(SocialException.class)
    public ResponseEntity<Map<String, String>> socialError(SocialException e) {
        return ResponseEntity.badRequest().body(Map.of("error", e.getMessage()));
    }
}
