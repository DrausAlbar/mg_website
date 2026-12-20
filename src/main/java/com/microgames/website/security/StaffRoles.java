package com.microgames.website.security;

import java.util.Set;

/**
 * Roles del personal: pueden entrar en la herramienta de administración (/admin). Los mismos que
 * GamePrincipal.isStaff en Fallen Empire.
 */
public final class StaffRoles {

    public static final String MASTER = "ROLE_MASTER";
    public static final String MODERATOR = "ROLE_MODERATOR";
    public static final Set<String> ALL = Set.of(MASTER, MODERATOR);

    private StaffRoles() {
    }

    public static boolean isStaff(CustomUserDetails user) {
        return user != null && ALL.contains(user.getAuthorityName());
    }
}
