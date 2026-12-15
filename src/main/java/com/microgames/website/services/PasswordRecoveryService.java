package com.microgames.website.services;

import java.nio.charset.StandardCharsets;
import java.security.InvalidKeyException;
import java.security.NoSuchAlgorithmException;
import java.security.SecureRandom;
import java.time.Duration;
import java.util.List;
import java.util.Optional;

import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.authentication.rememberme.PersistentTokenRepository;
import org.springframework.stereotype.Service;

import com.microgames.website.entities.SecurityEventType;
import com.microgames.website.entities.UserData;
import com.microgames.website.entities.UserSecurity;
import com.microgames.website.repository.UserDataRepository;
import com.microgames.website.util.EmailNormalizer;
import com.microgames.website.util.PasswordPolicy;
import com.microgames.website.util.SecurityQuestions;

import jakarta.servlet.http.HttpServletRequest;

/**
 * Recuperación de contraseña con la pregunta de seguridad.
 *
 * Límites (contados en security_audit_log, así sobreviven a un reinicio):
 *  - 3 respuestas fallidas por correo cada 30 min;
 *  - 10 respuestas fallidas por IP cada 30 min;
 *  - 20 consultas de correo por IP cada 30 min.
 *
 * Si el correo no existe o no tiene pregunta, se muestra una pregunta "señuelo" y cualquier respuesta falla,
 * con el mismo comportamiento y tiempo de respuesta: así el formulario no revela qué correos están registrados.
 */
@Service
public class PasswordRecoveryService {

    private static final Logger log = LoggerFactory.getLogger(PasswordRecoveryService.class);

    public static final int MAX_FAILURES_PER_EMAIL = 3;
    private static final int MAX_FAILURES_PER_IP = 10;
    private static final int MAX_REQUESTS_PER_IP = 20;
    private static final Duration WINDOW = Duration.ofMinutes(30);

    private static final String TOO_MANY =
            "Demasiados intentos fallidos. Por seguridad, la recuperación está bloqueada durante 30 minutos.";

    /** Lo que se muestra en el paso 2: el correo y su pregunta (real o señuelo). */
    public record Challenge(String email, String question) implements java.io.Serializable {
    }

    private final UserDataRepository userDataRepository;
    private final PasswordEncoder passwordEncoder;
    private final SecurityAuditService auditService;
    private final AccountSecurityService accountSecurityService;
    private final PersistentTokenRepository rememberMeTokens;
    private final byte[] decoySecret;
    /** Hash de relleno para que comprobar un correo falso tarde lo mismo que uno real. */
    private final String dummyAnswerHash;

    public PasswordRecoveryService(UserDataRepository userDataRepository,
                                   PasswordEncoder passwordEncoder,
                                   SecurityAuditService auditService,
                                   AccountSecurityService accountSecurityService,
                                   PersistentTokenRepository rememberMeTokens,
                                   @Value("${security.recovery.decoy-secret:}") String decoySecret) {
        this.userDataRepository = userDataRepository;
        this.passwordEncoder = passwordEncoder;
        this.auditService = auditService;
        this.accountSecurityService = accountSecurityService;
        this.rememberMeTokens = rememberMeTokens;
        this.decoySecret = resolveSecret(decoySecret);
        this.dummyAnswerHash = passwordEncoder.encode("respuesta-de-relleno");
    }

    /** Paso 1: el usuario escribe su correo. Devuelve la pregunta que hay que mostrarle. */
    public Challenge start(String rawEmail, HttpServletRequest request) {
        String email = EmailNormalizer.normalize(rawEmail);
        if (email == null || email.isBlank() || email.length() > 100 || !email.contains("@")) {
            throw new AccountException("Escribe un correo electrónico válido.");
        }
        String ip = request.getRemoteAddr();
        if (auditService.countByIpSince(ip, SecurityEventType.RECOVERY_REQUESTED, WINDOW) >= MAX_REQUESTS_PER_IP) {
            throw new AccountException("Demasiadas solicitudes desde tu conexión. Espera unos minutos.");
        }
        auditService.record(SecurityEventType.RECOVERY_REQUESTED, null, email, request);

        String question = findSecurity(email)
                .filter(UserSecurity::hasSecurityQuestion)
                .map(UserSecurity::getSecurityQuestion)
                .orElseGet(() -> decoyQuestion(email));
        return new Challenge(email, question);
    }

    /** Paso 2: respuesta + contraseña nueva. Si todo es correcto, cambia la contraseña. */
    public void complete(String email, String answer, String newPassword, String confirmation,
                         HttpServletRequest request) {
        String ip = request.getRemoteAddr();
        if (auditService.countByIpSince(ip, SecurityEventType.RECOVERY_FAILED, WINDOW) >= MAX_FAILURES_PER_IP
                || auditService.countByEmailSinceLast(email, SecurityEventType.RECOVERY_FAILED, SecurityEventType.PASSWORD_RESET, WINDOW) >= MAX_FAILURES_PER_EMAIL) {
            auditService.record(SecurityEventType.RECOVERY_BLOCKED, null, email, request);
            throw new AccountException(TOO_MANY);
        }

        // Los errores de la contraseña nueva no cuentan como intento fallido.
        List<String> passwordErrors = PasswordPolicy.validate(newPassword, confirmation);
        if (!passwordErrors.isEmpty()) {
            throw new AccountException(passwordErrors);
        }

        Optional<UserSecurity> security = findSecurity(email).filter(UserSecurity::hasSecurityQuestion);
        String normalized = SecurityQuestions.normalizeAnswer(answer);
        boolean correct;
        if (security.isPresent()) {
            correct = passwordEncoder.matches(normalized, security.get().getSecurityAnswerHash());
        } else {
            passwordEncoder.matches(normalized, dummyAnswerHash); // mismo coste que una comprobación real
            correct = false;
        }

        if (!correct) {
            auditService.record(SecurityEventType.RECOVERY_FAILED, null, email, request);
            long left = MAX_FAILURES_PER_EMAIL
                    - auditService.countByEmailSinceLast(email, SecurityEventType.RECOVERY_FAILED, SecurityEventType.PASSWORD_RESET, WINDOW);
            throw new AccountException(left > 0
                    ? "Respuesta incorrecta. Te queda" + (left == 1 ? " 1 intento." : "n " + left + " intentos.")
                    : TOO_MANY);
        }

        Long userId = security.get().getId();
        accountSecurityService.resetPassword(userId, newPassword);
        rememberMeTokens.removeUserTokens(email); // invalida los "recordarme" de otros equipos
        auditService.record(SecurityEventType.PASSWORD_RESET, userId, email, request);
    }

    private Optional<UserSecurity> findSecurity(String email) {
        return userDataRepository.findByEmailForLogin(email).map(UserData::getUserSecurity);
    }

    /** Pregunta señuelo estable para un correo que no existe (siempre la misma para el mismo correo). */
    private String decoyQuestion(String email) {
        try {
            Mac mac = Mac.getInstance("HmacSHA256");
            mac.init(new SecretKeySpec(decoySecret, "HmacSHA256"));
            byte[] digest = mac.doFinal(email.getBytes(StandardCharsets.UTF_8));
            int index = Math.floorMod(digest[0] << 8 | (digest[1] & 0xFF), SecurityQuestions.QUESTIONS.size());
            return SecurityQuestions.QUESTIONS.get(index);
        } catch (NoSuchAlgorithmException | InvalidKeyException e) {
            throw new IllegalStateException(e);
        }
    }

    private static byte[] resolveSecret(String configured) {
        if (configured != null && !configured.isBlank()) {
            return configured.getBytes(StandardCharsets.UTF_8);
        }
        log.warn("security.recovery.decoy-secret no está configurado (RECOVERY_DECOY_SECRET): se usa uno aleatorio. "
                + "Las preguntas señuelo cambiarán en cada reinicio.");
        byte[] random = new byte[32];
        new SecureRandom().nextBytes(random);
        return random;
    }
}
