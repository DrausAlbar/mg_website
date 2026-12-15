package com.microgames.website.services;

import java.time.Duration;
import java.time.Instant;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.microgames.website.dto.SocialViews.ChatMessageView;
import com.microgames.website.dto.SocialViews.ChatUpdate;
import com.microgames.website.dto.SocialViews.InviteGameView;
import com.microgames.website.entities.DirectMessage;
import com.microgames.website.repository.DirectMessageRepository;
import com.microgames.website.repository.UserDataRepository;

@Service
public class MessageService {

    /** Mensajes que se cargan al abrir un chat. */
    private static final int HISTORY_SIZE = 50;
    /** Máximo de mensajes nuevos que devuelve una consulta de actualización. */
    private static final int UPDATE_LIMIT = 200;

    /** Antispam: como mucho 20 mensajes por minuto y usuario. */
    private static final int MAX_MESSAGES_PER_WINDOW = 20;
    private static final Duration RATE_WINDOW = Duration.ofMinutes(1);

    private record Window(Instant start, int count) {
    }

    private final Map<Long, Window> sentByUser = new ConcurrentHashMap<>();

    private final DirectMessageRepository messageRepository;
    private final UserDataRepository userDataRepository;
    private final FriendshipService friendshipService;
    private final PresenceService presenceService;
    private final GameInviteService gameInviteService;

    public MessageService(DirectMessageRepository messageRepository,
                          UserDataRepository userDataRepository,
                          FriendshipService friendshipService,
                          PresenceService presenceService,
                          GameInviteService gameInviteService) {
        this.messageRepository = messageRepository;
        this.userDataRepository = userDataRepository;
        this.friendshipService = friendshipService;
        this.presenceService = presenceService;
        this.gameInviteService = gameInviteService;
    }

    /** Partidas de Fallen Empire a las que se puede invitar a ese amigo. */
    @Transactional(readOnly = true)
    public List<InviteGameView> invitableGames(Long me, String friendUsername) {
        Long friend = friendshipService.requireFriend(me, friendUsername);
        return gameInviteService.invitableGames(me, friend);
    }

    /**
     * Invita a un amigo a una partida: un mensaje con un botón para unirse. Solo a partidas en las que está quien
     * invita, sin terminar, con plazas y en las que el amigo aún no está; al pulsar el botón, el juego vuelve a
     * comprobarlo todo al unirlo.
     */
    @Transactional
    public ChatMessageView invite(Long me, String friendUsername, long gameId) {
        Long friend = friendshipService.requireFriend(me, friendUsername);
        InviteGameView game = gameInviteService.invitableGames(me, friend).stream()
                .filter(g -> g.id() == gameId)
                .findFirst()
                .orElseThrow(() -> new SocialException("No puedes invitar a tu amigo a esa partida."));
        checkRate(me);
        DirectMessage saved = messageRepository.save(DirectMessage.invite(
                userDataRepository.getReferenceById(me),
                userDataRepository.getReferenceById(friend),
                "Te invito a la partida «" + game.name() + "» de Fallen Empire.",
                game.id()));
        return toView(saved, me);
    }

    /** Envía un mensaje a un amigo. */
    @Transactional
    public ChatMessageView send(Long me, String friendUsername, String rawContent) {
        Long friend = friendshipService.requireFriend(me, friendUsername);
        String content = normalize(rawContent);
        if (content.isEmpty()) {
            throw new SocialException("El mensaje está vacío.");
        }
        if (content.codePointCount(0, content.length()) > DirectMessage.MAX_LENGTH) {
            throw new SocialException("El mensaje no puede tener más de " + DirectMessage.MAX_LENGTH + " caracteres.");
        }
        checkRate(me);

        DirectMessage saved = messageRepository.save(new DirectMessage(
                userDataRepository.getReferenceById(me),
                userDataRepository.getReferenceById(friend),
                content));
        return toView(saved, me);
    }

    /**
     * Mensajes de la conversación con un amigo: los últimos 50 si afterId es 0,
     * o solo los posteriores a afterId. Marca como leídos los recibidos.
     */
    @Transactional
    public ChatUpdate conversation(Long me, String friendUsername, long afterId) {
        Long friend = friendshipService.requireFriend(me, friendUsername);

        List<DirectMessage> messages;
        if (afterId <= 0) {
            messages = new ArrayList<>(messageRepository.findLatest(me, friend, PageRequest.of(0, HISTORY_SIZE)));
            Collections.reverse(messages);
        } else {
            messages = messageRepository.findAfter(me, friend, afterId, PageRequest.of(0, UPDATE_LIMIT));
        }

        if (messages.stream().anyMatch(m -> m.getRecipientId().equals(me) && m.getReadAt() == null)) {
            messageRepository.markRead(me, friend, Instant.now());
        }

        return new ChatUpdate(messages.stream().map(m -> toView(m, me)).toList(), presenceService.isOnline(friend));
    }

    /**
     * Borra un mensaje de la conversación con un amigo, solo para quien lo borra: se oculta, no se elimina, y el
     * amigo lo sigue viendo. Vale para los enviados y para los recibidos.
     */
    @Transactional
    public void hide(Long me, String friendUsername, long messageId) {
        Long friend = friendshipService.requireFriend(me, friendUsername);
        DirectMessage m = messageRepository.findById(messageId)
                .filter(x -> (x.getSenderId().equals(me) && x.getRecipientId().equals(friend))
                        || (x.getSenderId().equals(friend) && x.getRecipientId().equals(me)))
                .orElseThrow(() -> new SocialException("Ese mensaje no existe."));
        m.hideFor(me);
    }

    /** Mensajes sin leer por remitente. */
    @Transactional(readOnly = true)
    public Map<Long, Long> unreadBySender(Long me) {
        Map<Long, Long> result = new HashMap<>();
        for (Object[] row : messageRepository.countUnreadBySender(me)) {
            result.put((Long) row[0], (Long) row[1]);
        }
        return result;
    }

    private static String normalize(String raw) {
        return raw == null ? "" : raw.replace("\r\n", "\n").replace('\r', '\n').strip();
    }

    private void checkRate(Long me) {
        Instant now = Instant.now();
        Window w = sentByUser.compute(me, (id, old) -> (old == null || old.start().plus(RATE_WINDOW).isBefore(now))
                ? new Window(now, 1)
                : new Window(old.start(), old.count() + 1));
        if (w.count() > MAX_MESSAGES_PER_WINDOW) {
            throw new SocialException("Estás enviando mensajes muy rápido. Espera un momento.");
        }
    }

    private static ChatMessageView toView(DirectMessage m, Long me) {
        return new ChatMessageView(m.getId(), m.getSenderId().equals(me), m.getContent(), m.getSentAt().toEpochMilli(),
                m.getInviteGameId());
    }
}
