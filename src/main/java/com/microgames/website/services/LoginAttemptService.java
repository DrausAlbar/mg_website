package com.microgames.website.services;

import java.time.LocalDateTime;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.microgames.website.repository.UserDataRepository;

@Service
public class LoginAttemptService {

    private static final int MAX_ATTEMPTS = 3;
    private static final long LOCK_MINUTES = 15;

    private final UserDataRepository userDataRepository;

    public LoginAttemptService(UserDataRepository userDataRepository) {
        this.userDataRepository = userDataRepository;
    }

    @Transactional
    public void registerFailure(String email) {
        userDataRepository.findByEmail(email).ifPresent(user -> {
            LocalDateTime now = LocalDateTime.now();
            int attempts = user.getFailedAttempts() + 1;
            user.setLastAttempt(now);

            if (attempts >= MAX_ATTEMPTS) {
                user.setLockedUntil(now.plusMinutes(LOCK_MINUTES));
                user.setFailedAttempts(0); // el contador empieza de cero al terminar el bloqueo
            } else {
                user.setFailedAttempts(attempts);
            }
            userDataRepository.save(user);
        });
    }

    @Transactional
    public void registerSuccess(Long userId) {
        userDataRepository.findById(userId).ifPresent(user -> {
            user.setFailedAttempts(0);
            user.setLockedUntil(null);
            userDataRepository.save(user);
        });
    }
}