package com.microgames.website.services;

import java.time.Duration;
import java.time.Instant;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

import org.springframework.stereotype.Service;

/**
 * Quién está conectado a la web: un usuario está "online" si ha hecho alguna petición
 * en los últimos 2 minutos. Las páginas envían un latido cada 45 s (static/js/presence.js).
 * Se guarda en memoria: vale para una sola instancia de la web y se pierde al reiniciar.
 */
@Service
public class PresenceService {

    private static final Duration ONLINE_WINDOW = Duration.ofMinutes(2);
    private static final int CLEANUP_THRESHOLD = 10_000;

    private final Map<Long, Instant> lastSeen = new ConcurrentHashMap<>();

    public void touch(Long userId) {
        if (lastSeen.size() > CLEANUP_THRESHOLD) {
            Instant limit = Instant.now().minus(ONLINE_WINDOW);
            lastSeen.values().removeIf(t -> t.isBefore(limit));
        }
        lastSeen.put(userId, Instant.now());
    }

    public void markOffline(Long userId) {
        lastSeen.remove(userId);
    }

    public boolean isOnline(Long userId) {
        Instant t = lastSeen.get(userId);
        return t != null && t.isAfter(Instant.now().minus(ONLINE_WINDOW));
    }
}
