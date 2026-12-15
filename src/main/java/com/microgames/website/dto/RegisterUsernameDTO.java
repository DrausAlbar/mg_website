package com.microgames.website.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;

public class RegisterUsernameDTO {

    /** Máximo 20: es el tamaño de la columna user_profile.username. */
    @NotBlank(message = "El nombre de usuario es obligatorio")
    @Pattern(regexp = "^[A-Za-z0-9_.-]{3,20}$",
             message = "El nombre de usuario debe tener entre 3 y 20 caracteres: letras, números, guion bajo, punto o guion")
    private String username;

    public String getUsername() {
        return username;
    }

    public void setUsername(String username) {
        this.username = username == null ? null : username.trim();
    }

}
