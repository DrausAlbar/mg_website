package com.microgames.website.services;

import java.time.LocalDateTime;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.microgames.website.repository.UserDataRepository;

@Service
public class LoginAttemptService {

    private static final int MAX_ATTEMPTS = 5;
    private static final long LOCK_MINUTES = 15;
    /** Si el último fallo es más antiguo que esto, el contador vuelve a empezar. */
    private static final long ATTEMPT_WINDOW_MINUTES = 15;

    private final UserDataRepository userDataRepository;

    public LoginAttemptService(UserDataRepository userDataRepository) {
        this.userDataRepository = userDataRepository;
    }

    @Transactional
    public void registerFailure(String email) {
        userDataRepository.findByEmail(email).ifPresent(user -> {
            LocalDateTime now = LocalDateTime.now();

            int previous = user.getFailedAttempts();
            if (user.getLastAttempt() == null
                    || user.getLastAttempt().isBefore(now.minusMinutes(ATTEMPT_WINDOW_MINUTES))) {
                previous = 0;
            }
            int attempts = previous + 1;
            user.setLastAttempt(now);

            if (attempts >= MAX_ATTEMPTS) {
                user.setLockedUntil(now.plusMinutes(LOCK_MINUTES));
                user.setFailedAttempts(0); // el contador empieza de cero al terminar el bloqueo
            } else {
                user.setFailedAttempts(attempts);
            }
        });
    }

    @Transactional
    public void registerSuccess(Long userId) {
        userDataRepository.findById(userId).ifPresent(user -> {
            user.setFailedAttempts(0);
            user.setLockedUntil(null);
        });
    }
}
