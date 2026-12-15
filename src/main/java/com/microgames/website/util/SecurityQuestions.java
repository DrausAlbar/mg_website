package com.microgames.website.util;

import java.nio.charset.StandardCharsets;
import java.text.Normalizer;
import java.util.List;
import java.util.Locale;

/** Preguntas de seguridad disponibles y normalización de las respuestas. */
public final class SecurityQuestions {

    public static final List<String> QUESTIONS = List.of(
            "¿Cómo se llamaba tu primera mascota?",
            "¿En qué ciudad nació tu madre?",
            "¿Cómo se llamaba tu primer colegio?",
            "¿Cómo se llamaba tu mejor amigo de la infancia?",
            "¿Cuál fue tu primer videojuego?",
            "¿En qué calle vivías de pequeño?");

    public static final int MIN_ANSWER_LENGTH = 2;
    public static final int MAX_ANSWER_LENGTH = 64;

    private SecurityQuestions() {
    }

    /**
     * Normaliza la respuesta para compararla sin que importen mayúsculas, acentos ni espacios:
     * "  Señor   Bigotes " y "senor bigotes" son la misma respuesta.
     */
    public static String normalizeAnswer(String answer) {
        if (answer == null) {
            return "";
        }
        String noAccents = Normalizer.normalize(answer, Normalizer.Form.NFD).replaceAll("\\p{M}", "");
        return noAccents.toLowerCase(Locale.ROOT).replaceAll("\\s+", " ").strip();
    }

    /** Null si la respuesta (ya normalizada) es válida; si no, el error. */
    public static String validateAnswer(String normalized) {
        if (normalized.length() < MIN_ANSWER_LENGTH || normalized.length() > MAX_ANSWER_LENGTH) {
            return "La respuesta debe tener entre " + MIN_ANSWER_LENGTH + " y " + MAX_ANSWER_LENGTH + " caracteres.";
        }
        if (normalized.getBytes(StandardCharsets.UTF_8).length > PasswordPolicy.MAX_BYTES) {
            return "La respuesta es demasiado larga.";
        }
        return null;
    }
}
