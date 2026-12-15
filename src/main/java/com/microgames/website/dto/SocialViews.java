package com.microgames.website.dto;

import java.util.List;

/** Datos que la sección social envía a las plantillas y a la API JSON. */
public final class SocialViews {

    private SocialViews() {
    }

    /**
     * Un amigo en la lista: su avatar (clase de Font Awesome), si está conectado y cuántos mensajes suyos quedan
     * por leer.
     */
    public record FriendView(String username, String avatarIcon, boolean online, long unread) {
    }

    /** Solicitud de amistad pendiente (recibida o enviada). */
    public record FriendRequestView(Long id, String username, long createdAtEpochMs) {
    }

    /** Todo lo que muestra la página /social. */
    public record SocialOverview(List<FriendView> friends,
                                 List<FriendRequestView> incoming,
                                 List<FriendRequestView> outgoing) {
    }

    /** Respuesta de /social/api/friends para refrescar la lista sin recargar. */
    public record FriendsUpdate(List<FriendView> friends, long pendingRequests) {
    }

    /**
     * Un mensaje del chat; mine = lo envió el usuario que consulta. inviteGameId: partida de Fallen Empire a la que
     * invita (null si es un mensaje normal).
     */
    public record ChatMessageView(Long id, boolean mine, String content, long sentAtEpochMs, Long inviteGameId) {
    }

    /** Partida a la que se puede invitar a un amigo. */
    public record InviteGameView(long id, String name) {
    }

    /** Respuesta de /social/api/chat/{usuario}. */
    public record ChatUpdate(List<ChatMessageView> messages, boolean friendOnline) {
    }
}
