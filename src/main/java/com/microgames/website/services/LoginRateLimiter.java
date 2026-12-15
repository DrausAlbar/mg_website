package com.microgames.website.services;

import java.time.Duration;
import java.time.Instant;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

import org.springframework.stereotype.Service;

/**
 * Límite de intentos de login fallidos por IP, en memoria.
 * Frena a quien prueba muchas contraseñas o intenta bloquear cuentas ajenas.
 * Detrás de un proxy inverso, getRemoteAddr() es la IP del proxy: habría que
 * activar server.forward-headers-strategy para usar la IP real.
 */
@Service
public class LoginRateLimiter {

    private static final int MAX_FAILURES_PER_IP = 10;
    private static final Duration WINDOW = Duration.ofMinutes(15);
    private static final int CLEANUP_THRESHOLD = 10_000;

    private record Window(Instant start, int failures) {
    }

    private final Map<String, Window> failuresByIp = new ConcurrentHashMap<>();

    public boolean isBlocked(String ip) {
        Window w = failuresByIp.get(ip);
        return w != null && !isExpired(w, Instant.now()) && w.failures() >= MAX_FAILURES_PER_IP;
    }

    public void registerFailure(String ip) {
        Instant now = Instant.now();
        if (failuresByIp.size() > CLEANUP_THRESHOLD) {
            failuresByIp.values().removeIf(w -> isExpired(w, now));
        }
        failuresByIp.compute(ip, (key, w) -> (w == null || isExpired(w, now))
                ? new Window(now, 1)
                : new Window(w.start(), w.failures() + 1));
    }

    private static boolean isExpired(Window w, Instant now) {
        return w.start().plus(WINDOW).isBefore(now);
    }
}
