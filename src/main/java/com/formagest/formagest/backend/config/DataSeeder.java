package com.formagest.formagest.backend.config;

import com.formagest.formagest.backend.model.User;
import com.formagest.formagest.backend.model.enums.Role;
import com.formagest.formagest.backend.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.CommandLineRunner;
import org.springframework.context.annotation.Profile;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;

@Component
@Profile("dev")  // ← uniquement en développement
@RequiredArgsConstructor
@Slf4j
public class DataSeeder implements CommandLineRunner {

    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;

    @Override
    public void run(String... args) {
        seedAdmin();
        seedFormateur();
        seedParticipant();
    }

    private void seedAdmin() {
        if (!userRepository.existsByEmail("admin@formagest.fr")) {
            userRepository.save(User.builder()
                .firstName("Camille")
                .lastName("Martin")
                .email("admin@formagest.fr")
                .password(passwordEncoder.encode("Admin@2026"))
                .role(Role.ADMIN)
                .enabled(true)
                .build());
            log.info("Admin créé → admin@formagest.fr / Admin@2026");
        }
    }

    private void seedFormateur() {
        if (!userRepository.existsByEmail("formateur@formagest.fr")) {
            userRepository.save(User.builder()
                .firstName("Sophie")
                .lastName("Laurent")
                .email("formateur@formagest.fr")
                .password(passwordEncoder.encode("Form@2026"))
                .role(Role.FORMATEUR)
                .enabled(true)
                .build());
            log.info("Formateur créé → formateur@formagest.fr / Form@2026");
        }
    }

    private void seedParticipant() {
        if (!userRepository.existsByEmail("apprenant@formagest.fr")) {
            userRepository.save(User.builder()
                .firstName("Lucas")
                .lastName("Martin")
                .email("apprenant@formagest.fr")
                .password(passwordEncoder.encode("App@2026"))
                .role(Role.APPRENANT)
                .enabled(true)
                .build());
            log.info("Apprenant créé → apprenant@formagest.fr / App@2026");
        }
    }
}