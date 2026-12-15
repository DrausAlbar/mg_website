package com.microgames.website.config;

import java.util.List;

import org.springframework.boot.CommandLineRunner;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import com.microgames.website.entities.Authority;
import com.microgames.website.repository.AuthorityRepository;

@Configuration
public class AuthoritySeeder {

    /**
     * El orden importa: en una BD nueva ROLE_USER queda con id 5, que es el valor por defecto
     * de user_authority.authority_id (ver UserAuthority).
     */
    private static final List<String> ROLES = List.of(
            "ROLE_ALERT",
            "ROLE_MASTER",
            "ROLE_MODERATOR",
            "ROLE_SUPPORT",
            "ROLE_USER");

    @Bean
    CommandLineRunner seedAuthorities(AuthorityRepository repository) {
        return args -> {
            for (String role : ROLES) {
                if (!repository.existsByAuthName(role)) {
                    repository.save(new Authority(role));
                }
            }
        };
    }
}
