package com.microgames.website.entities;

/** Categorías de las noticias. En la tabla se guarda el nombre de la constante. */
public enum NewsCategory {

    NOVEDADES("Novedades"),
    ACTUALIZACION("Actualización"),
    EVENTO("Evento"),
    MANTENIMIENTO("Mantenimiento"),
    COMUNIDAD("Comunidad");

    private final String label;

    NewsCategory(String label) {
        this.label = label;
    }

    public String getLabel() {
        return label;
    }

    /** La categoría de ese código, o null si no es ninguna (filas antiguas con texto libre). */
    public static NewsCategory fromCode(String code) {
        for (NewsCategory c : values()) {
            if (c.name().equals(code)) {
                return c;
            }
        }
        return null;
    }

    /** Nombre que se muestra: el de la categoría, o el texto tal cual si es una fila antigua. */
    public static String labelOf(String code) {
        NewsCategory c = fromCode(code);
        return c != null ? c.label : code;
    }
}
