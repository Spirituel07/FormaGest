package com.formagest.formagest.backend.dto.request;

import com.formagest.formagest.backend.model.enums.StatutParticipant;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
public class CreateParticipantRequest {

    @NotBlank(message = "Le prénom est obligatoire")
    @Size(max = 50, message = "50 caractères maximum")
    private String firstName;

    @NotBlank(message = "Le nom est obligatoire")
    @Size(max = 50, message = "50 caractères maximum")
    private String lastName;

    @NotBlank(message = "L'e-mail est obligatoire")
    @Email(message = "E-mail invalide")
    @Size(max = 100, message = "100 caractères maximum")
    private String email;

    /** Obligatoire à la création (contrôlé par le service), facultatif à la modification (vide = inchangé). */
    @Size(min = 8, max = 72, message = "Entre 8 et 72 caractères")
    private String password;

    private Long entrepriseId;

    @Size(max = 20, message = "20 caractères maximum")
    private String telephone;

    @Size(max = 100, message = "100 caractères maximum")
    private String ville;

    private StatutParticipant statut = StatutParticipant.ACTIF;
}
