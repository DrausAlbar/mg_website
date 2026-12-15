package com.microgames.website.services;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.microgames.website.dto.ProfileForm;
import com.microgames.website.entities.UserData;
import com.microgames.website.entities.UserProfile;
import com.microgames.website.repository.UserDataRepository;
import com.microgames.website.repository.UserProfileRepository;
import com.microgames.website.util.ProfileOptions;

/** Lectura y edición de los datos del perfil ("Mi perfil"). */
@Service
public class ProfileService {

    private static final LocalDate MIN_BIRTH_DATE = LocalDate.of(1900, 1, 1);

    private final UserDataRepository userDataRepository;
    private final UserProfileRepository userProfileRepository;

    public ProfileService(UserDataRepository userDataRepository, UserProfileRepository userProfileRepository) {
        this.userDataRepository = userDataRepository;
        this.userProfileRepository = userProfileRepository;
    }

    /** Formulario relleno con los datos guardados. */
    @Transactional(readOnly = true)
    public ProfileForm load(Long userId) {
        UserProfile profile = requireProfile(userId);
        ProfileForm form = new ProfileForm();
        form.setFirstname(profile.getFirstname());
        form.setLastname(profile.getLastname());
        form.setBirthDate(profile.getBirthDate());
        form.setAvatarImg(ProfileOptions.isAvatar(profile.getAvatarImg()) ? profile.getAvatarImg() : ProfileOptions.DEFAULT_ID);
        form.setTheme(ProfileOptions.isTheme(profile.getTheme()) ? profile.getTheme() : ProfileOptions.DEFAULT_ID);
        form.setBio(profile.getBio());
        return form;
    }

    @Transactional(readOnly = true)
    public String email(Long userId) {
        return userDataRepository.findById(userId).map(UserData::getEmail).orElse(null);
    }

    /** Comprobaciones que no hace la validación del formulario. Devuelve los errores (vacío si todo va bien). */
    public List<String> validate(ProfileForm form) {
        List<String> errors = new ArrayList<>();
        if (form.getBirthDate() != null
                && (form.getBirthDate().isBefore(MIN_BIRTH_DATE) || form.getBirthDate().isAfter(LocalDate.now()))) {
            errors.add("La fecha de nacimiento no es válida.");
        }
        if (!ProfileOptions.isAvatar(form.getAvatarImg())) {
            errors.add("Elige un avatar de la lista.");
        }
        if (!ProfileOptions.isTheme(form.getTheme())) {
            errors.add("Elige un tema de la lista.");
        }
        return errors;
    }

    /** Guarda el perfil (todo menos el nombre de usuario, que no se puede cambiar). */
    @Transactional
    public void update(Long userId, ProfileForm form) {
        UserProfile profile = requireProfile(userId);
        profile.setFirstname(form.getFirstname());
        profile.setLastname(form.getLastname());
        profile.setBirthDate(form.getBirthDate());
        profile.setAvatarImg(form.getAvatarImg());
        profile.setTheme(form.getTheme());
        profile.setBio(form.getBio());
    }

    private UserProfile requireProfile(Long userId) {
        return userProfileRepository.findById(userId)
                .orElseThrow(() -> new IllegalStateException("Perfil no encontrado: id=" + userId));
    }
}
