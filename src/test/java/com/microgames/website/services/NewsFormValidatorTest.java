package com.microgames.website.services;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.LocalDateTime;

import org.junit.jupiter.api.Test;

import com.microgames.website.dto.NewsForm;
import com.microgames.website.entities.NewsCategory;
import com.microgames.website.entities.NewsGame;

class NewsFormValidatorTest {

    private static final LocalDateTime NOW = LocalDateTime.of(2026, 12, 20, 12, 0);

    private static NewsForm valid() {
        NewsForm f = new NewsForm();
        f.setTitle("  Versión 0.1  ");
        f.setAutor("Admin");
        f.setCategory("ACTUALIZACION");
        f.setGame("FALLEN_EMPIRE");
        f.setBody("Texto");
        return f;
    }

    @Test
    void formularioValidoSeLimpia() {
        NewsFormValidator.Result r = NewsFormValidator.validate(valid(), false, NOW);
        assertTrue(r.ok());
        assertEquals("Versión 0.1", r.clean().title());
        assertEquals(NewsCategory.ACTUALIZACION, r.clean().category());
        assertEquals(NewsGame.FALLEN_EMPIRE, r.clean().game());
        assertNull(r.clean().summary());
        assertNull(r.clean().publishedAt());
    }

    @Test
    void camposObligatorios() {
        NewsForm f = new NewsForm();
        NewsFormValidator.Result r = NewsFormValidator.validate(f, false, NOW);
        assertFalse(r.ok());
        assertEquals(4, r.errors().size()); // título, autor, texto y categoría
    }

    @Test
    void publicarAhoraPoneLaFechaActual() {
        NewsForm f = valid();
        f.setPublishedAt("2030-01-01T10:00");
        assertEquals(NOW, NewsFormValidator.validate(f, true, NOW).clean().publishedAt());
    }

    @Test
    void lasFechasSeLeenDelCampoDatetimeLocal() {
        NewsForm f = valid();
        f.setPublishedAt("2026-12-24T09:30");
        f.setExpiresAt("2026-12-31T23:59");
        NewsFormValidator.Result r = NewsFormValidator.validate(f, false, NOW);
        assertEquals(LocalDateTime.of(2026, 12, 24, 9, 30), r.clean().publishedAt());
        assertEquals(LocalDateTime.of(2026, 12, 31, 23, 59), r.clean().expiresAt());
    }

    @Test
    void laCaducidadDebeIrDespues() {
        NewsForm f = valid();
        f.setPublishedAt("2026-12-24T09:30");
        f.setExpiresAt("2026-12-24T09:30");
        assertFalse(NewsFormValidator.validate(f, false, NOW).ok());
    }

    @Test
    void fechaMalEscrita() {
        NewsForm f = valid();
        f.setExpiresAt("mañana");
        assertFalse(NewsFormValidator.validate(f, false, NOW).ok());
    }

    @Test
    void categoriaFueraDeLaLista() {
        NewsForm f = valid();
        f.setCategory("Novedades"); // texto libre de una fila antigua
        assertFalse(NewsFormValidator.validate(f, false, NOW).ok());
    }
}
