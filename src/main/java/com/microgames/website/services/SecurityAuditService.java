package com.microgames.website.services;

import java.time.Duration;
import java.time.Instant;
import java.util.List;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

import com.microgames.website.entities.SecurityAuditLog;
import com.microgames.website.entities.SecurityEventType;
import com.microgames.website.repository.SecurityAuditLogRepository;
import com.microgames.website.repository.UserDataRepository;

import jakarta.servlet.http.HttpServletRequest;

/** Registro de seguridad (tabla security_audit_log y log de la aplicación). */
@Service
public class SecurityAuditService {

    private static final Logger log = LoggerFactory.getLogger(SecurityAuditService.class);
    private static final Duration RETENTION = Duration.ofDays(90);

    private final SecurityAuditLogRepository auditRepository;
    private final UserDataRepository userDataRepository;

    public SecurityAuditService(SecurityAuditLogRepository auditRepository, UserDataRepository userDataRepository) {
        this.auditRepository = auditRepository;
        this.userDataRepository = userDataRepository;
    }

    /**
     * Registra un evento. Si userId es null se busca por el correo.
     * Va en su propia transacción: el registro se guarda aunque la operación que lo provoca falle.
     */
    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public void record(SecurityEventType type, Long userId, String email, HttpServletRequest request) {
        Long resolvedId = userId != null || email == null ? userId : userDataRepository.findIdByEmail(email).orElse(null);
        String ip = request.getRemoteAddr();
        auditRepository.save(new SecurityAuditLog(type, resolvedId, email, ip, request.getHeader("User-Agent")));

        if (type.isWarning()) {
            log.warn("Seguridad: {} (usuario={}, correo={}, ip={})", type, resolvedId, email, ip);
        } else {
            log.info("Seguridad: {} (usuario={}, ip={})", type, resolvedId, ip);
        }
    }

    @Transactional(readOnly = true)
    public long countByEmailSince(String email, SecurityEventType type, Duration window) {
        return auditRepository.countByEmailAndEventTypeAndCreatedAtAfter(email, type.name(), Instant.now().minus(window));
    }

    /**
     * Como countByEmailSince, pero sin contar lo anterior al último evento resetType
     * (p. ej. los fallos de recuperación anteriores a un cambio de contraseña correcto).
     */
    @Transactional(readOnly = true)
    public long countByEmailSinceLast(String email, SecurityEventType type, SecurityEventType resetType,
                                      Duration window) {
        Instant since = Instant.now().minus(window);
        Instant lastReset = auditRepository.findTopByEmailAndEventTypeOrderByCreatedAtDesc(email, resetType.name())
                .map(SecurityAuditLog::getCreatedAt)
                .orElse(null);
        if (lastReset != null && lastReset.isAfter(since)) {
            since = lastReset;
        }
        return auditRepository.countByEmailAndEventTypeAndCreatedAtAfter(email, type.name(), since);
    }

    @Transactional(readOnly = true)
    public long countByIpSince(String ip, SecurityEventType type, Duration window) {
        return auditRepository.countByIpAddressAndEventTypeAndCreatedAtAfter(ip, type.name(), Instant.now().minus(window));
    }

    /** Últimos eventos de la cuenta, para mostrarlos en "Mi cuenta". */
    @Transactional(readOnly = true)
    public List<SecurityAuditLog> recentForUser(Long userId) {
        return auditRepository.findTop15ByUserIdOrderByCreatedAtDesc(userId);
    }

    /** Cada día a las 4:00 borra los eventos de más de 90 días. */
    @Scheduled(cron = "0 0 4 * * *")
    @Transactional
    public void purgeOld() {
        int deleted = auditRepository.deleteOlderThan(Instant.now().minus(RETENTION));
        if (deleted > 0) {
            log.info("Registro de seguridad: {} eventos antiguos borrados", deleted);
        }
    }
}
