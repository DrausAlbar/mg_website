package com.microgames.website.entities;

/** Tipos de evento del registro de seguridad, con el texto que ve el usuario en "Mi cuenta". */
public enum SecurityEventType {
    LOGIN_FAILED("Inicio de sesión fallido", true),
    RECOVERY_REQUESTED("Recuperación de contraseña solicitada", false),
    RECOVERY_FAILED("Respuesta de seguridad incorrecta", true),
    RECOVERY_BLOCKED("Recuperación bloqueada por demasiados intentos", true),
    PASSWORD_RESET("Contraseña cambiada con la pregunta de seguridad", false),
    SECURITY_QUESTION_SET("Pregunta de seguridad configurada", false),
    SECURITY_QUESTION_FAILED("Contraseña incorrecta al cambiar la pregunta de seguridad", true),
    PASSWORD_CHANGED("Contraseña cambiada desde Mi cuenta", false),
    PASSWORD_CHANGE_FAILED("Contraseña actual incorrecta al cambiar la contraseña", true);

    private final String label;
    private final boolean warning;

    SecurityEventType(String label, boolean warning) {
        this.label = label;
        this.warning = warning;
    }

    public String getLabel() {
        return label;
    }

    /** Si el evento es sospechoso (se marca en rojo). */
    public boolean isWarning() {
        return warning;
    }
}
