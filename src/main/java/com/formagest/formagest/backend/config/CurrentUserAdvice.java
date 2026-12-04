package com.formagest.formagest.backend.config;

import com.formagest.formagest.backend.common.GestionUtils;
import com.formagest.formagest.backend.model.enums.Role;
import com.formagest.formagest.backend.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.ControllerAdvice;
import org.springframework.web.bind.annotation.ModelAttribute;

import java.security.Principal;

/** Expose « currentUser » (nom, initiales, profil) à toutes les pages pour l'en-tête du layout. */
@ControllerAdvice
@RequiredArgsConstructor
public class CurrentUserAdvice {

    private final UserRepository userRepository;

    public record CurrentUser(String fullName, String initials, String roleLabel) {}

    @ModelAttribute("currentUser")
    public CurrentUser currentUser(Principal principal) {
        if (principal == null) {
            return null;
        }
        return userRepository.findByEmail(principal.getName())
                .map(u -> new CurrentUser(
                        GestionUtils.fullName(u.getFirstName(), u.getLastName()),
                        GestionUtils.initials(u.getFirstName(), u.getLastName()),
                        u.getRole() == Role.ADMIN ? "Admin" : u.getRole() == Role.FORMATEUR ? "Formateur" : "Apprenant"))
                .orElse(null);
    }
}
