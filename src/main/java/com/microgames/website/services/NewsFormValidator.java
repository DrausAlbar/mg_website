package com.microgames.website.services;

import java.time.LocalDateTime;
import java.time.format.DateTimeParseException;
import java.util.ArrayList;
import java.util.List;

import com.microgames.website.dto.NewsForm;
import com.microgames.website.entities.NewsCategory;
import com.microgames.website.entities.NewsGame;
import com.microgames.website.entities.WebDashboard;

/**
 * Comprueba el formulario de una noticia y lo convierte en valores limpios. Pura (sin Spring ni BD): la usa
 * {@link NewsAdminService}, que solo guarda si no hay errores.
 */
public final class NewsFormValidator {

    /** Valores ya comprobados, listos para copiar a la entidad. */
    public record Clean(String title, String autor, NewsCategory category, NewsGame game, String summary,
                        String body, boolean pinned, LocalDateTime publishedAt, LocalDateTime expiresAt) {
    }

    /** Resultado: los errores (vacío si está bien) y, si está bien, los valores. */
    public record Result(List<String> errors, Clean clean) {
        public boolean ok() {
            return errors.isEmpty();
        }
    }

    private NewsFormValidator() {
    }

    /**
     * @param publishNow si se pulsó "Publicar ahora": la fecha de publicación pasa a ser {@code now}
     */
    public static Result validate(NewsForm form, boolean publishNow, LocalDateTime now) {
        List<String> errors = new ArrayList<>();
        String title = required(form.getTitle(), "El título", WebDashboard.MAX_TITLE, errors);
        String autor = required(form.getAutor(), "El autor", WebDashboard.MAX_AUTHOR, errors);
        String body = required(form.getBody(), "El texto", WebDashboard.MAX_BODY, errors);
        String summary = optional(form.getSummary(), "El resumen", WebDashboard.MAX_SUMMARY, errors);
        NewsCategory category = NewsCategory.fromCode(form.getCategory());
        if (category == null) {
            errors.add("Elige una categoría.");
        }
        NewsGame game = NewsGame.fromCode(form.getGame());
        LocalDateTime publishedAt = publishNow ? now : dateTime(form.getPublishedAt(), "Publicación", errors);
        LocalDateTime expiresAt = dateTime(form.getExpiresAt(), "Caducidad", errors);
        if (expiresAt != null && publishedAt != null && !expiresAt.isAfter(publishedAt)) {
            errors.add("La caducidad debe ser posterior a la publicación.");
        }
        if (!errors.isEmpty()) {
            return new Result(errors, null);
        }
        return new Result(List.of(), new Clean(title, autor, category, game, summary, body, form.isPinned(),
                publishedAt, expiresAt));
    }

    private static String required(String raw, String label, int max, List<String> errors) {
        String value = raw == null ? "" : raw.strip();
        if (value.isEmpty() || value.length() > max) {
            errors.add(label + " debe tener entre 1 y " + max + " caracteres.");
        }
        return value;
    }

    /** Vacío = null. */
    private static String optional(String raw, String label, int max, List<String> errors) {
        String value = raw == null ? "" : raw.strip();
        if (value.length() > max) {
            errors.add(label + " puede tener como mucho " + max + " caracteres.");
        }
        return value.isEmpty() ? null : value;
    }

    private static LocalDateTime dateTime(String raw, String label, List<String> errors) {
        if (raw == null || raw.isBlank()) {
            return null;
        }
        try {
            return LocalDateTime.parse(raw.strip());
        } catch (DateTimeParseException e) {
            errors.add(label + ": fecha no válida.");
            return null;
        }
    }
}
