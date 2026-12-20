package com.microgames.website.entities;

/** Juego al que se refiere una noticia. En la tabla se guarda el nombre de la constante. */
public enum NewsGame {

    GENERAL("General"),
    FALLEN_EMPIRE("Fallen Empire");

    private final String label;

    NewsGame(String label) {
        this.label = label;
    }

    public String getLabel() {
        return label;
    }

    /** El juego de ese código; si no es ninguno, {@link #GENERAL}. */
    public static NewsGame fromCode(String code) {
        for (NewsGame g : values()) {
            if (g.name().equals(code)) {
                return g;
            }
        }
        return GENERAL;
    }
}
