package com.microgames.website.repository;

import java.time.Instant;
import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import com.microgames.website.entities.SecurityAuditLog;

/** eventType se pasa como nombre del enum (SecurityEventType.name()), igual que se guarda. */
public interface SecurityAuditLogRepository extends JpaRepository<SecurityAuditLog, Long> {

    long countByEmailAndEventTypeAndCreatedAtAfter(String email, String eventType, Instant after);

    long countByIpAddressAndEventTypeAndCreatedAtAfter(String ipAddress, String eventType, Instant after);

    List<SecurityAuditLog> findTop15ByUserIdOrderByCreatedAtDesc(Long userId);

    Optional<SecurityAuditLog> findTopByEmailAndEventTypeOrderByCreatedAtDesc(String email, String eventType);

    @Modifying
    @Query("DELETE FROM SecurityAuditLog l WHERE l.createdAt < :limit")
    int deleteOlderThan(@Param("limit") Instant limit);
}
