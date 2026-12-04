package com.formagest.formagest.backend.dto.request;

import com.formagest.formagest.backend.model.enums.Role;
import jakarta.validation.constraints.NotBlank;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
public class LoginRequest {

    @NotBlank(message = "L'e-mail est obligatoire")
    private String email;

    @NotBlank(message = "Le mot de passe est obligatoire")
    private String password;

    /** Profil choisi sur l'écran de connexion (optionnel : si absent, aucune vérification de profil). */
    private Role role;
}
