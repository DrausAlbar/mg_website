package com.microgames.website.repository;

import java.time.Instant;

/** Estado de una cuenta que AccountStatusFilter comprueba periódicamente en las sesiones abiertas. */
public record AccountStatus(boolean banned, Instant passwordChangedAt) {
}
