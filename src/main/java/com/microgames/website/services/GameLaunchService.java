package com.microgames.website.services;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.security.SecureRandom;
import java.time.Instant;
import java.util.Base64;
import java.util.HexFormat;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.microgames.website.entities.LoginToken;
import com.microgames.website.entities.UserProfile;
import com.microgames.website.repository.LoginTokenRepository;
import com.microgames.website.repository.UserProfileRepository;

@Service
public class GameLaunchService {

    private static final long TOKEN_TTL_SECONDS = 30;
    private static final long PURGE_AFTER_SECONDS = 3600;

    private final SecureRandom secureRandom = new SecureRandom();
    private final LoginTokenRepository loginTokenRepository;
    private final UserProfileRepository userProfileRepository;

    public GameLaunchService(LoginTokenRepository loginTokenRepository,
                             UserProfileRepository userProfileRepository) {
        this.loginTokenRepository = loginTokenRepository;
        this.userProfileRepository = userProfileRepository;
    }

    /** Crea un token de un solo uso (30 s) y devuelve su valor en claro; en BD solo queda el hash. */
    @Transactional
    public String issueToken(Long userId, String authorityName) {
        String username = userProfileRepository.findById(userId)
                .map(UserProfile::getUsername)
                .orElseThrow(() -> new IllegalStateException("Perfil incompleto: id=" + userId));

        long now = Instant.now().getEpochSecond();
        loginTokenRepository.deleteExpiredBefore(now - PURGE_AFTER_SECONDS); // limpieza oportunista

        byte[] bytes = new byte[32];
        secureRandom.nextBytes(bytes);
        String rawToken = Base64.getUrlEncoder().withoutPadding().encodeToString(bytes);

        LoginToken token = new LoginToken();
        token.setTokenHash(sha256Hex(rawToken));
        token.setUserId(userId);
        token.setUsername(username);
        token.setExpiresAtEpoch(now + TOKEN_TTL_SECONDS);
        token.setAuthorityName(authorityName);
        loginTokenRepository.save(token);

        return rawToken;
    }

    private static String sha256Hex(String value) {
        try {
            MessageDigest digest = MessageDigest.getInstance("SHA-256");
            return HexFormat.of().formatHex(digest.digest(value.getBytes(StandardCharsets.UTF_8)));
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException(e);
        }
    }
}
