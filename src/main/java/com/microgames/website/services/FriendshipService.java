package com.microgames.website.services;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.microgames.website.dto.SocialViews.FriendRequestView;
import com.microgames.website.dto.SocialViews.FriendView;
import com.microgames.website.dto.SocialViews.SocialOverview;
import com.microgames.website.entities.Friendship;
import com.microgames.website.entities.FriendshipStatus;
import com.microgames.website.entities.UserProfile;
import com.microgames.website.repository.FriendshipRepository;
import com.microgames.website.repository.UserDataRepository;
import com.microgames.website.repository.UserProfileRepository;
import com.microgames.website.util.ProfileOptions;

@Service
public class FriendshipService {

    /** Máximo de solicitudes enviadas sin responder, para evitar spam. */
    private static final int MAX_PENDING_SENT = 50;

    private final FriendshipRepository friendshipRepository;
    private final UserDataRepository userDataRepository;
    private final UserProfileRepository userProfileRepository;
    private final PresenceService presenceService;

    public FriendshipService(FriendshipRepository friendshipRepository,
                             UserDataRepository userDataRepository,
                             UserProfileRepository userProfileRepository,
                             PresenceService presenceService) {
        this.friendshipRepository = friendshipRepository;
        this.userDataRepository = userDataRepository;
        this.userProfileRepository = userProfileRepository;
        this.presenceService = presenceService;
    }

    /**
     * Envía una solicitud de amistad. Si el otro ya nos la había enviado, se aceptan directamente.
     * Devuelve el mensaje que se muestra al usuario.
     */
    @Transactional
    public String sendRequest(Long me, String rawUsername) {
        String username = rawUsername == null ? "" : rawUsername.trim();
        if (username.isEmpty()) {
            throw new SocialException("Escribe un nombre de usuario.");
        }
        UserProfile target = userProfileRepository.findByUsername(username)
                .orElseThrow(() -> new SocialException("No existe ningún usuario con ese nombre."));
        Long other = target.getId();
        if (other.equals(me)) {
            throw new SocialException("No puedes agregarte a ti mismo.");
        }

        var existing = friendshipRepository.findPair(Math.min(me, other), Math.max(me, other));
        if (existing.isPresent()) {
            Friendship f = existing.get();
            if (f.getStatus() == FriendshipStatus.ACCEPTED) {
                throw new SocialException("Ya eres amigo de " + target.getUsername() + ".");
            }
            if (f.getRequesterId().equals(me)) {
                throw new SocialException("Ya le enviaste una solicitud a " + target.getUsername() + ".");
            }
            f.accept();
            return target.getUsername() + " ya te había enviado una solicitud: ahora sois amigos.";
        }

        if (friendshipRepository.countSentWithStatus(me, FriendshipStatus.PENDING) >= MAX_PENDING_SENT) {
            throw new SocialException("Tienes demasiadas solicitudes sin responder. Cancela alguna antes de enviar más.");
        }

        friendshipRepository.saveAndFlush(new Friendship(
                userDataRepository.getReferenceById(Math.min(me, other)),
                userDataRepository.getReferenceById(Math.max(me, other)),
                userDataRepository.getReferenceById(me)));
        return "Solicitud enviada a " + target.getUsername() + ".";
    }

    /** Acepta una solicitud recibida. */
    @Transactional
    public String accept(Long me, Long friendshipId) {
        Friendship f = findIncomingPending(me, friendshipId);
        f.accept();
        return "Ahora eres amigo de " + usernameOf(f.getOtherUserId(me)) + ".";
    }

    /** Rechaza una solicitud recibida. */
    @Transactional
    public String reject(Long me, Long friendshipId) {
        Friendship f = findIncomingPending(me, friendshipId);
        friendshipRepository.delete(f);
        return "Solicitud rechazada.";
    }

    /** Cancela una solicitud enviada por mí. */
    @Transactional
    public String cancel(Long me, Long friendshipId) {
        Friendship f = friendshipRepository.findById(friendshipId)
                .filter(x -> x.getStatus() == FriendshipStatus.PENDING && x.getRequesterId().equals(me))
                .orElseThrow(() -> new SocialException("Esa solicitud ya no existe."));
        friendshipRepository.delete(f);
        return "Solicitud cancelada.";
    }

    /** Elimina a un amigo. Los mensajes se conservan, pero ya no se pueden enviar nuevos. */
    @Transactional
    public String remove(Long me, String username) {
        Long other = requireFriend(me, username);
        friendshipRepository.findPair(Math.min(me, other), Math.max(me, other))
                .ifPresent(friendshipRepository::delete);
        return username + " ya no está en tu lista de amigos.";
    }

    /** Devuelve el id del amigo con ese nombre, o lanza SocialException si no sois amigos. */
    @Transactional(readOnly = true)
    public Long requireFriend(Long me, String username) {
        Long other = userProfileRepository.findByUsername(username == null ? "" : username.trim())
                .map(UserProfile::getId)
                .orElseThrow(() -> new SocialException("No existe ningún usuario con ese nombre."));
        boolean friends = friendshipRepository.findPair(Math.min(me, other), Math.max(me, other))
                .filter(f -> f.getStatus() == FriendshipStatus.ACCEPTED)
                .isPresent();
        if (!friends) {
            throw new SocialException("Solo puedes chatear con tus amigos.");
        }
        return other;
    }

    @Transactional(readOnly = true)
    public long countIncomingPending(Long me) {
        return friendshipRepository.countIncomingPending(me);
    }

    /**
     * Amigos (conectados primero, luego por nombre), solicitudes recibidas y enviadas.
     * unreadBySender: mensajes sin leer de cada amigo (ver MessageService).
     */
    @Transactional(readOnly = true)
    public SocialOverview overview(Long me, Map<Long, Long> unreadBySender) {
        List<Friendship> all = friendshipRepository.findAllForUser(me);
        Map<Long, UserProfile> profiles = profiles(all.stream().map(f -> f.getOtherUserId(me)).collect(Collectors.toSet()));

        List<FriendView> friends = new ArrayList<>();
        List<FriendRequestView> incoming = new ArrayList<>();
        List<FriendRequestView> outgoing = new ArrayList<>();

        for (Friendship f : all) {
            Long other = f.getOtherUserId(me);
            UserProfile profile = profiles.get(other);
            String name = profile != null ? profile.getUsername() : "(sin nombre)";
            String avatar = ProfileOptions.avatarIcon(profile != null ? profile.getAvatarImg() : ProfileOptions.DEFAULT_ID);
            if (f.getStatus() == FriendshipStatus.ACCEPTED) {
                friends.add(new FriendView(name, avatar, presenceService.isOnline(other),
                        unreadBySender.getOrDefault(other, 0L)));
            } else {
                var view = new FriendRequestView(f.getId(), name, f.getCreatedAt().toEpochMilli());
                (f.getRequesterId().equals(me) ? outgoing : incoming).add(view);
            }
        }

        friends.sort(Comparator.comparing(FriendView::online).reversed()
                .thenComparing(FriendView::username, String.CASE_INSENSITIVE_ORDER));
        incoming.sort(Comparator.comparingLong(FriendRequestView::createdAtEpochMs).reversed());
        outgoing.sort(Comparator.comparingLong(FriendRequestView::createdAtEpochMs).reversed());
        return new SocialOverview(friends, incoming, outgoing);
    }

    private Friendship findIncomingPending(Long me, Long friendshipId) {
        return friendshipRepository.findById(friendshipId)
                .filter(f -> f.getStatus() == FriendshipStatus.PENDING
                        && f.involves(me)
                        && !f.getRequesterId().equals(me))
                .orElseThrow(() -> new SocialException("Esa solicitud ya no existe."));
    }

    private String usernameOf(Long userId) {
        return userProfileRepository.findById(userId).map(UserProfile::getUsername).orElse("(sin nombre)");
    }

    private Map<Long, UserProfile> profiles(Set<Long> ids) {
        Map<Long, UserProfile> profiles = new HashMap<>();
        userProfileRepository.findAllById(ids).forEach(p -> profiles.put(p.getId(), p));
        return profiles;
    }

    /** Ficha de un amigo para la cabecera del chat (nombre y avatar), o SocialException si no sois amigos. */
    @Transactional(readOnly = true)
    public FriendView friend(Long me, String username, Map<Long, Long> unreadBySender) {
        Long other = requireFriend(me, username);
        UserProfile profile = userProfileRepository.findById(other).orElse(null);
        String name = profile != null ? profile.getUsername() : username;
        String avatar = ProfileOptions.avatarIcon(profile != null ? profile.getAvatarImg() : ProfileOptions.DEFAULT_ID);
        return new FriendView(name, avatar, presenceService.isOnline(other), unreadBySender.getOrDefault(other, 0L));
    }
}
