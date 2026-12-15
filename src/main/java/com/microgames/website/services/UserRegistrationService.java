package com.microgames.website.services;

import java.util.ArrayList;
import java.util.List;

import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.microgames.website.dto.RegisterDTO;
import com.microgames.website.entities.Authority;
import com.microgames.website.entities.UserAuthority;
import com.microgames.website.entities.UserData;
import com.microgames.website.entities.UserSecurity;
import com.microgames.website.repository.AuthorityRepository;
import com.microgames.website.repository.UserDataRepository;
import com.microgames.website.util.PasswordPolicy;

@Service
public class UserRegistrationService {

    private static final String DEFAULT_ROLE = "ROLE_USER";

    private final UserDataRepository userDataRepository;
    private final AuthorityRepository authorityRepository;
    private final PasswordEncoder passwordEncoder;

    public UserRegistrationService(UserDataRepository userDataRepository,
                                   AuthorityRepository authorityRepository,
                                   PasswordEncoder passwordEncoder) {
        this.userDataRepository = userDataRepository;
        this.authorityRepository = authorityRepository;
        this.passwordEncoder = passwordEncoder;
    }

    public List<String> validate(RegisterDTO dto) {
        List<String> errors = new ArrayList<>();

        if (userDataRepository.existsByEmail(dto.getEmail())) {
            errors.add("Ese correo ya está registrado.");
        }
        errors.addAll(PasswordPolicy.validate(dto.getPassword(), dto.getConfirmPassword()));
        return errors;
    }

    @Transactional
    public UserData registerUser(RegisterDTO dto) {
        Authority defaultRole = authorityRepository.findByAuthName(DEFAULT_ROLE)
                .orElseThrow(() -> new IllegalStateException("No existe el rol " + DEFAULT_ROLE));

        UserData user = new UserData();
        user.setEmail(dto.getEmail());

        UserSecurity security = new UserSecurity();
        security.setPasswordHash(passwordEncoder.encode(dto.getPassword()));
        user.setUserSecurity(security);

        UserAuthority userAuthority = new UserAuthority();
        userAuthority.setAuthority(defaultRole);
        user.setUserAuthority(userAuthority); // el setter enlaza userData; cascade ALL lo guarda

        return userDataRepository.save(user);
    }
}
