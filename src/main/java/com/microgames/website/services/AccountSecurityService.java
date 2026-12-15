package com.microgames.website.services;

import java.time.Duration;
import java.time.Instant;
import java.util.List;

import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.microgames.website.entities.SecurityEventType;
import com.microgames.website.entities.UserData;
import com.microgames.website.entities.UserSecurity;
import com.microgames.website.repository.UserDataRepository;
import com.microgames.website.util.PasswordPolicy;
import com.microgames.website.util.SecurityQuestions;

import jakarta.servlet.http.HttpServletRequest;

/** Pregunta de seguridad de la cuenta y cambio de contraseña. */
@Service
public class AccountSecurityService {

    /**
     * Intentos con la contraseña actual incorrecta (al cambiar la pregunta o la contraseña), sumados:
     * protege la contraseña si alguien usa una sesión abierta ajena.
     */
    private static final int MAX_CURRENT_PASSWORD_FAILURES = 5;
    private static final Duration WINDOW = Duration.ofMinutes(30);

    private final UserDataRepository userDataRepository;
    private final PasswordEncoder passwordEncoder;
    private final SecurityAuditService auditService;

    public AccountSecurityService(UserDataRepository userDataRepository,
                                  PasswordEncoder passwordEncoder,
                                  SecurityAuditService auditService) {
        this.userDataRepository = userDataRepository;
        this.passwordEncoder = passwordEncoder;
        this.auditService = auditService;
    }

    /** Pregunta configurada, o null si no tiene. */
    @Transactional(readOnly = true)
    public String currentQuestion(Long userId) {
        return userDataRepository.findById(userId)
                .map(UserData::getUserSecurity)
                .filter(UserSecurity::hasSecurityQuestion)
                .map(UserSecurity::getSecurityQuestion)
                .orElse(null);
    }

    /** Guarda la pregunta y la respuesta (cifrada). Exige la contraseña actual. */
    @Transactional
    public void setSecurityQuestion(Long userId, int questionIndex, String answer, String currentPassword,
                                    HttpServletRequest request) {
        UserData user = userDataRepository.findById(userId)
                .orElseThrow(() -> new IllegalStateException("Usuario no encontrado: id=" + userId));
        UserSecurity security = user.getUserSecurity();

        checkCurrentPasswordLimit(user.getEmail());
        if (questionIndex < 0 || questionIndex >= SecurityQuestions.QUESTIONS.size()) {
            throw new AccountException("Elige una pregunta de la lista.");
        }
        String normalized = SecurityQuestions.normalizeAnswer(answer);
        String answerError = SecurityQuestions.validateAnswer(normalized);
        if (answerError != null) {
            throw new AccountException(answerError);
        }
        if (currentPassword == null || !passwordEncoder.matches(currentPassword, security.getPasswordHash())) {
            auditService.record(SecurityEventType.SECURITY_QUESTION_FAILED, userId, user.getEmail(), request);
            throw new AccountException("La contraseña actual no es correcta.");
        }

        security.setSecurityQuestion(SecurityQuestions.QUESTIONS.get(questionIndex));
        security.setSecurityAnswerHash(passwordEncoder.encode(normalized));
        auditService.record(SecurityEventType.SECURITY_QUESTION_SET, userId, user.getEmail(), request);
    }

    /**
     * Cambio de contraseña desde "Mi cuenta": exige la contraseña actual.
     * Los errores de la contraseña nueva no cuentan como intento fallido; una contraseña actual
     * incorrecta sí (se registra y suma al límite).
     */
    @Transactional
    public void changePassword(Long userId, String currentPassword, String newPassword, String confirmation,
                               HttpServletRequest request) {
        UserData user = userDataRepository.findById(userId)
                .orElseThrow(() -> new IllegalStateException("Usuario no encontrado: id=" + userId));
        UserSecurity security = user.getUserSecurity();

        checkCurrentPasswordLimit(user.getEmail());
        List<String> errors = PasswordPolicy.validate(newPassword, confirmation);
        if (!errors.isEmpty()) {
            throw new AccountException(errors);
        }
        if (currentPassword == null || !passwordEncoder.matches(currentPassword, security.getPasswordHash())) {
            auditService.record(SecurityEventType.PASSWORD_CHANGE_FAILED, userId, user.getEmail(), request);
            throw new AccountException("La contraseña actual no es correcta.");
        }
        if (passwordEncoder.matches(newPassword, security.getPasswordHash())) {
            throw new AccountException("La contraseña nueva debe ser distinta de la actual.");
        }

        resetPassword(userId, newPassword);
        auditService.record(SecurityEventType.PASSWORD_CHANGED, userId, user.getEmail(), request);
    }

    private void checkCurrentPasswordLimit(String email) {
        long failures = auditService.countByEmailSince(email, SecurityEventType.SECURITY_QUESTION_FAILED, WINDOW)
                + auditService.countByEmailSince(email, SecurityEventType.PASSWORD_CHANGE_FAILED, WINDOW);
        if (failures >= MAX_CURRENT_PASSWORD_FAILURES) {
            throw new AccountException("Demasiados intentos con la contraseña incorrecta. Inténtalo dentro de 30 minutos.");
        }
    }

    /**
     * Cambia la contraseña y desbloquea el login. Marca la fecha del cambio para que
     * AccountStatusFilter cierre las sesiones abiertas antes.
     */
    @Transactional
    public void resetPassword(Long userId, String newPassword) {
        UserData user = userDataRepository.findById(userId)
                .orElseThrow(() -> new IllegalStateException("Usuario no encontrado: id=" + userId));
        UserSecurity security = user.getUserSecurity();
        security.setPasswordHash(passwordEncoder.encode(newPassword));
        security.setPasswordChangedAt(Instant.now());
        user.setFailedAttempts(0);
        user.setLockedUntil(null);
    }
}
