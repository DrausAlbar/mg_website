package com.microgames.website.util;

import java.util.List;

/**
 * Avatares y temas que el usuario puede elegir en su perfil.
 * En la base de datos se guarda solo el id (user_profile.avatar_img y user_profile.theme).
 */
public final class ProfileOptions {

    /** Avatar: icono de Font Awesome. */
    public record Avatar(int id, String name, String icon) {
    }

    /**
     * Tema: dos colores de los que sale toda la paleta de la web (ver microgames01.css).
     * accent: enlaces, botones y selección; debe ser claro, porque el texto de los botones usa base.
     * base: fondo; debe ser muy oscuro, porque el texto es claro.
     */
    public record Theme(int id, String name, String accent, String base) {
    }

    public static final List<Avatar> AVATARS = List.of(
            new Avatar(1, "Astronauta", "fa-user-astronaut"),
            new Avatar(2, "Cohete", "fa-rocket"),
            new Avatar(3, "Robot", "fa-robot"),
            new Avatar(4, "Fantasma", "fa-ghost"),
            new Avatar(5, "Dragón", "fa-dragon"),
            new Avatar(6, "Gato", "fa-cat"),
            new Avatar(7, "Caballo de ajedrez", "fa-chess-knight"),
            new Avatar(8, "Dado", "fa-dice-d20"));

    public static final List<Theme> THEMES = List.of(
            new Theme(1, "Cielo", "#38BDF8", "#0F172A"),
            new Theme(2, "Esmeralda", "#34D399", "#0A1A15"),
            new Theme(3, "Ámbar", "#FBBF24", "#19130A"),
            new Theme(4, "Rosa", "#F472B6", "#1B0F17"),
            new Theme(5, "Violeta", "#A78BFA", "#130F24"),
            new Theme(6, "Coral", "#FB7185", "#1C0D11"),
            new Theme(7, "Océano", "#22D3EE", "#04161C"),
            new Theme(8, "Volcán", "#FB923C", "#180A05"),
            new Theme(9, "Lima", "#A3E635", "#0D1407"),
            new Theme(10, "Medianoche", "#818CF8", "#07080F"),
            new Theme(11, "Grafito", "#E2E8F0", "#121315"));

    public static final int DEFAULT_ID = 1;

    private ProfileOptions() {
    }

    public static boolean isAvatar(int id) {
        return AVATARS.stream().anyMatch(a -> a.id() == id);
    }

    public static boolean isTheme(int id) {
        return THEMES.stream().anyMatch(t -> t.id() == id);
    }

    /** Icono del avatar; el de por defecto si el id no existe. */
    public static String avatarIcon(int id) {
        return AVATARS.stream().filter(a -> a.id() == id).findFirst().orElse(AVATARS.get(0)).icon();
    }

    /** Tema elegido; el de por defecto si el id no existe. */
    public static Theme theme(int id) {
        return THEMES.stream().filter(t -> t.id() == id).findFirst().orElse(THEMES.get(0));
    }
}
