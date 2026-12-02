package com.formagest.formateur;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

import java.time.LocalDate;
import java.util.List;

public final class FormateurDtos {

    private FormateurDtos() {
    }

    public record NextSession(long id, String titre, LocalDate dateDebut, LocalDate dateFin, String lieu) {
    }

    public record Formateur(
            long id, long userId, String firstName, String lastName, String email,
            String specialite, String telephone, String disponibilite,
            long nbFormations, NextSession prochaineSession) {
    }

    public record FormateurList(List<Formateur> items, long total) {
    }

    public record SessionLine(long id, String code, String titre, LocalDate dateDebut, LocalDate dateFin,
                              String lieu, String statut) {
    }

    public record FormateurDetail(Formateur formateur, List<SessionLine> sessions) {
    }

    public record Request(
            @NotBlank(message = "Le prénom est obligatoire") @Size(max = 50, message = "50 caractères maximum") String firstName,
            @NotBlank(message = "Le nom est obligatoire") @Size(max = 50, message = "50 caractères maximum") String lastName,
            @NotBlank(message = "L'e-mail est obligatoire") @Email(message = "E-mail invalide")
            @Size(max = 100, message = "100 caractères maximum") String email,
            // Obligatoire à la création, facultatif à la modification (vide = inchangé).
            @Size(min = 8, max = 72, message = "Entre 8 et 72 caractères") String password,
            @Size(max = 100, message = "100 caractères maximum") String specialite,
            @Size(max = 20, message = "20 caractères maximum") String telephone,
            @Pattern(regexp = "DISPONIBLE|EN_SESSION|INDISPONIBLE", message = "Disponibilité invalide") String disponibilite) {
    }
}
