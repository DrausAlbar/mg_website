package com.microgames.website.util;

import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;

/** Reglas de contraseña comunes al registro y a la recuperación. */
public final class PasswordPolicy {

    public static final int MIN_LENGTH = 8;
    public static final int MAX_LENGTH = 64;
    /** BCrypt solo admite 72 bytes; con más, encode() lanza una excepción. */
    public static final int MAX_BYTES = 72;

    private PasswordPolicy() {
    }

    /** Devuelve los errores encontrados (lista vacía si la contraseña es válida). */
    public static List<String> validate(String password, String confirmation) {
        List<String> errors = new ArrayList<>();
        if (password == null || password.isBlank()) {
            errors.add("La contraseña es obligatoria.");
            return errors;
        }
        if (password.length() < MIN_LENGTH || password.length() > MAX_LENGTH) {
            errors.add("La contraseña debe tener entre " + MIN_LENGTH + " y " + MAX_LENGTH + " caracteres.");
        } else if (password.getBytes(StandardCharsets.UTF_8).length > MAX_BYTES) {
            errors.add("La contraseña es demasiado larga: usa menos caracteres especiales (acentos, emojis...).");
        }
        if (!password.equals(confirmation)) {
            errors.add("Las contraseñas no coinciden.");
        }
        return errors;
    }
}
