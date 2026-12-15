package com.microgames.website.entities;

import java.time.Instant;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Index;
import jakarta.persistence.Table;

/**
 * Registro de seguridad: intentos fallidos y cambios sensibles de la cuenta.
 * Sin clave foránea a user_data a propósito: también se registran intentos contra correos que no existen.
 * Los límites de intentos se calculan contando filas de esta tabla.
 */
@Entity
@Table(name = "security_audit_log",
       indexes = {
           @Index(name = "idx_sal_email_type_time", columnList = "email, event_type, created_at"),
           @Index(name = "idx_sal_ip_type_time", columnList = "ip_address, event_type, created_at"),
           @Index(name = "idx_sal_user_time", columnList = "user_id, created_at")
       })
public class SecurityAuditLog {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    /**
     * Nombre de SecurityEventType. Se guarda como String a propósito: con un enum, Hibernate crea un CHECK
     * con los valores existentes que ddl-auto=update no actualiza, y añadir un tipo nuevo rompería los INSERT.
     */
    @Column(name = "event_type", nullable = false, length = 32)
    private String eventType;

    /** Usuario afectado; null si el correo no corresponde a ninguna cuenta. */
    @Column(name = "user_id")
    private Long userId;

    @Column(length = 100)
    private String email;

    @Column(name = "ip_address", length = 45)
    private String ipAddress;

    @Column(name = "user_agent", length = 255)
    private String userAgent;

    @Column(name = "created_at", nullable = false)
    private Instant createdAt = Instant.now();

    protected SecurityAuditLog() {
    }

    public SecurityAuditLog(SecurityEventType eventType, Long userId, String email, String ipAddress, String userAgent) {
        this.eventType = eventType.name();
        this.userId = userId;
        this.email = truncate(email, 100);
        this.ipAddress = truncate(ipAddress, 45);
        this.userAgent = truncate(userAgent, 255);
    }

    private static String truncate(String value, int max) {
        return value == null || value.length() <= max ? value : value.substring(0, max);
    }

    public Long getId() {
        return id;
    }

    public SecurityEventType getEventType() {
        return SecurityEventType.valueOf(eventType);
    }

    public Long getUserId() {
        return userId;
    }

    public String getEmail() {
        return email;
    }

    public String getIpAddress() {
        return ipAddress;
    }

    public String getUserAgent() {
        return userAgent;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }
}
