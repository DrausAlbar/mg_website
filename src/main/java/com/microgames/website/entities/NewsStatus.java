package com.microgames.website.entities;

import java.time.LocalDateTime;

/** Estado de una noticia, calculado a partir de sus fechas (no se guarda). */
public enum NewsStatus {

    DRAFT("Borrador"),
    SCHEDULED("Programada"),
    PUBLISHED("Publicada"),
    EXPIRED("Caducada");

    private final String label;

    NewsStatus(String label) {
        this.label = label;
    }

    public String getLabel() {
        return label;
    }

    /** Solo las publicadas salen en la portada. */
    public boolean isVisible() {
        return this == PUBLISHED;
    }

    /**
     * Sin fecha de publicación: borrador. Antes de esa fecha: programada. Desde la fecha de caducidad (si la hay):
     * caducada. En medio: publicada.
     */
    public static NewsStatus of(LocalDateTime publishedAt, LocalDateTime expiresAt, LocalDateTime now) {
        if (publishedAt == null) {
            return DRAFT;
        }
        if (now.isBefore(publishedAt)) {
            return SCHEDULED;
        }
        if (expiresAt != null && !now.isBefore(expiresAt)) {
            return EXPIRED;
        }
        return PUBLISHED;
    }
}
