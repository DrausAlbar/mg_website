package com.microgames.website.dto;

import java.time.LocalDate;

import org.springframework.format.annotation.DateTimeFormat;

import jakarta.validation.constraints.Size;

/**
 * Formulario de "Mi perfil". Los textos vacíos se guardan como null.
 * El nombre de usuario y el correo no están aquí: no se pueden cambiar.
 */
public class ProfileForm {

    @Size(max = 64, message = "El nombre no puede pasar de 64 caracteres")
    private String firstname;

    @Size(max = 64, message = "Los apellidos no pueden pasar de 64 caracteres")
    private String lastname;

    @DateTimeFormat(iso = DateTimeFormat.ISO.DATE)
    private LocalDate birthDate;

    private int avatarImg = 1;

    private int theme = 1;

    @Size(max = 500, message = "La biografía no puede pasar de 500 caracteres")
    private String bio;

    private static String clean(String value) {
        if (value == null) {
            return null;
        }
        String trimmed = value.strip();
        return trimmed.isEmpty() ? null : trimmed;
    }

    public String getFirstname() {
        return firstname;
    }

    public void setFirstname(String firstname) {
        this.firstname = clean(firstname);
    }

    public String getLastname() {
        return lastname;
    }

    public void setLastname(String lastname) {
        this.lastname = clean(lastname);
    }

    public LocalDate getBirthDate() {
        return birthDate;
    }

    public void setBirthDate(LocalDate birthDate) {
        this.birthDate = birthDate;
    }

    public int getAvatarImg() {
        return avatarImg;
    }

    public void setAvatarImg(int avatarImg) {
        this.avatarImg = avatarImg;
    }

    public int getTheme() {
        return theme;
    }

    public void setTheme(int theme) {
        this.theme = theme;
    }

    public String getBio() {
        return bio;
    }

    /** Normaliza los saltos de línea a \n para que el límite de 500 cuente igual en todos los navegadores. */
    public void setBio(String bio) {
        this.bio = clean(bio == null ? null : bio.replace("\r\n", "\n"));
    }
}
