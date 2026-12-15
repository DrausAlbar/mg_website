package com.microgames.website.services;

import java.util.ArrayList;
import java.util.List;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.microgames.website.dto.RegisterUsernameDTO;
import com.microgames.website.entities.UserData;
import com.microgames.website.entities.UserProfile;
import com.microgames.website.repository.UserDataRepository;
import com.microgames.website.repository.UserProfileRepository;
import com.microgames.website.security.ProfileCompletionFilter;

@Service
public class ProfileCompletionService {

    private final UserDataRepository userDataRepository;
    private final UserProfileRepository userProfileRepository;

    public ProfileCompletionService(UserDataRepository userDataRepository,
                                     UserProfileRepository userProfileRepository) {
        this.userDataRepository = userDataRepository;
        this.userProfileRepository = userProfileRepository;
    }

    public List<String> validate(RegisterUsernameDTO dto) {
        List<String> errors = new ArrayList<>();

        if (userProfileRepository.existsByUsername(dto.getUsername())) {
            errors.add("Ese nombre de usuario ya está en uso.");
        }
        return errors;
    }

    /** Lanza DataIntegrityViolationException si otro usuario se queda el nombre a la vez. */
    @Transactional
    public void completeProfile(Long userId, RegisterUsernameDTO dto) {
        UserData userData = userDataRepository.findById(userId)
                .orElseThrow(() -> new IllegalStateException("Usuario no encontrado: id=" + userId));

        UserProfile profile = userData.getUserProfile();
        if (profile == null) {
            profile = new UserProfile();
            userData.setUserProfile(profile); // encadena UserProfile.userData vía el setter de UserData
        }

        profile.setUsername(dto.getUsername());
        userData.setRegisterStatus(ProfileCompletionFilter.REGISTER_STATUS_COMPLETE);

        userDataRepository.saveAndFlush(userData); // flush: el fallo de unicidad salta aquí y no al hacer commit
    }
}
