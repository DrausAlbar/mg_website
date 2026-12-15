package com.microgames.website.entities;

import java.time.Instant;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Index;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;

/**
 * Mensaje privado entre dos amigos. Las conversaciones (chats) son la lista de mensajes entre ambos.
 * Borrar un mensaje solo lo oculta para quien lo borra (hiddenBySender / hiddenByRecipient): por seguridad, el
 * mensaje se conserva en la base de datos y el otro lo sigue viendo.
 */
@Entity
@Table(name = "social_message",
       indexes = {
           @Index(name = "idx_social_message_pair", columnList = "sender_id, recipient_id, id"),
           @Index(name = "idx_social_message_unread", columnList = "recipient_id, read_at")
       })
public class DirectMessage {

    public static final int MAX_LENGTH = 500;

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "sender_id", nullable = false)
    private UserData sender;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "recipient_id", nullable = false)
    private UserData recipient;

    @Column(nullable = false, length = MAX_LENGTH)
    private String content;

    @Column(name = "sent_at", nullable = false)
    private Instant sentAt = Instant.now();

    @Column(name = "read_at")
    private Instant readAt;

    @Column(name = "hidden_by_sender", nullable = false)
    private boolean hiddenBySender;

    @Column(name = "hidden_by_recipient", nullable = false)
    private boolean hiddenByRecipient;

    /** Invitación a una partida de Fallen Empire (fe_game.id); null en los mensajes normales. */
    @Column(name = "invite_game_id")
    private Long inviteGameId;

    protected DirectMessage() {
    }

    public DirectMessage(UserData sender, UserData recipient, String content) {
        this.sender = sender;
        this.recipient = recipient;
        this.content = content;
    }

    /** Mensaje de invitación a una partida: el chat lo muestra con un botón para unirse. */
    public static DirectMessage invite(UserData sender, UserData recipient, String content, Long gameId) {
        DirectMessage m = new DirectMessage(sender, recipient, content);
        m.inviteGameId = gameId;
        return m;
    }

    public Long getInviteGameId() {
        return inviteGameId;
    }

    public Long getId() {
        return id;
    }

    public Long getSenderId() {
        return sender.getId();
    }

    public Long getRecipientId() {
        return recipient.getId();
    }

    public String getContent() {
        return content;
    }

    public Instant getSentAt() {
        return sentAt;
    }

    public Instant getReadAt() {
        return readAt;
    }

    /** Oculta el mensaje para ese usuario (remitente o destinatario); al destinatario, además, se le da por leído. */
    public void hideFor(Long userId) {
        if (userId.equals(getSenderId())) {
            hiddenBySender = true;
        }
        if (userId.equals(getRecipientId())) {
            hiddenByRecipient = true;
            if (readAt == null) {
                readAt = Instant.now();
            }
        }
    }

    public boolean isHiddenFor(Long userId) {
        return (userId.equals(getSenderId()) && hiddenBySender) || (userId.equals(getRecipientId()) && hiddenByRecipient);
    }
}
