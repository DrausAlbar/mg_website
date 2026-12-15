package com.microgames.website.entities;

import java.time.Instant;

import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Index;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;

/**
 * Relación de amistad entre dos usuarios (una fila por pareja).
 * La pareja se guarda ordenada (userLow.id &lt; userHigh.id) para que la restricción
 * única impida tener A→B y B→A a la vez; requester indica quién envió la solicitud.
 */
@Entity
@Table(name = "social_friendship",
       uniqueConstraints = @UniqueConstraint(name = "uk_social_friendship_pair",
                                             columnNames = {"user_low_id", "user_high_id"}),
       indexes = @Index(name = "idx_social_friendship_high", columnList = "user_high_id"))
public class Friendship {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "user_low_id", nullable = false)
    private UserData userLow;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "user_high_id", nullable = false)
    private UserData userHigh;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "requester_id", nullable = false)
    private UserData requester;

    // VARCHAR y no ENUM nativo de MariaDB: así añadir un estado nuevo no exige cambiar la columna.
    @Enumerated(EnumType.STRING)
    @JdbcTypeCode(SqlTypes.VARCHAR)
    @Column(nullable = false, length = 16)
    private FriendshipStatus status = FriendshipStatus.PENDING;

    @Column(name = "created_at", nullable = false)
    private Instant createdAt = Instant.now();

    @Column(name = "accepted_at")
    private Instant acceptedAt;

    protected Friendship() {
    }

    /** userLow y userHigh deben venir ya ordenados por id. */
    public Friendship(UserData userLow, UserData userHigh, UserData requester) {
        this.userLow = userLow;
        this.userHigh = userHigh;
        this.requester = requester;
    }

    public void accept() {
        this.status = FriendshipStatus.ACCEPTED;
        this.acceptedAt = Instant.now();
    }

    public Long getId() {
        return id;
    }

    public Long getUserLowId() {
        return userLow.getId();
    }

    public Long getUserHighId() {
        return userHigh.getId();
    }

    public Long getRequesterId() {
        return requester.getId();
    }

    /** El otro miembro de la pareja. */
    public Long getOtherUserId(Long me) {
        return getUserLowId().equals(me) ? getUserHighId() : getUserLowId();
    }

    public boolean involves(Long userId) {
        return getUserLowId().equals(userId) || getUserHighId().equals(userId);
    }

    public FriendshipStatus getStatus() {
        return status;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }

    public Instant getAcceptedAt() {
        return acceptedAt;
    }
}
