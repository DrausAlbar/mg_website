package com.microgames.website.entities;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.time.LocalDateTime;

import org.junit.jupiter.api.Test;

class NewsStatusTest {

    private static final LocalDateTime NOW = LocalDateTime.of(2026, 12, 20, 12, 0);

    @Test
    void sinFechaEsBorrador() {
        assertEquals(NewsStatus.DRAFT, NewsStatus.of(null, NOW.plusDays(1), NOW));
    }

    @Test
    void fechaFuturaEsProgramada() {
        assertEquals(NewsStatus.SCHEDULED, NewsStatus.of(NOW.plusMinutes(1), null, NOW));
    }

    @Test
    void entreFechasEsPublicada() {
        assertEquals(NewsStatus.PUBLISHED, NewsStatus.of(NOW, null, NOW));
        assertEquals(NewsStatus.PUBLISHED, NewsStatus.of(NOW.minusDays(1), NOW.plusSeconds(1), NOW));
    }

    @Test
    void alLlegarLaCaducidadCaduca() {
        assertEquals(NewsStatus.EXPIRED, NewsStatus.of(NOW.minusDays(1), NOW, NOW));
    }
}
