package com.formagest.participant;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

public final class ParticipantDtos {

    private ParticipantDtos() {
    }

    public record Participant(
            long id, long userId, String firstName, String lastName, String email,
            Long entrepriseId, String entrepriseNom, String telephone, String ville, String statut,
            long nbFormations) {
    }

    public record ParticipantPage(List<Participant> items, long total, int page, int size) {
    }

    public record HistoryLine(long sessionId, String formationTitre, LocalDate dateDebut, LocalDate dateFin,
                              String sessionStatut, String inscriptionStatut, String resultat, BigDecimal note) {
    }

    public record Dossier(Participant participant, List<HistoryLine> historique) {
    }

    public record Request(
            @NotBlank(message = "Le prénom est obligatoire") @Size(max = 50, message = "50 caractères maximum") String firstName,
            @NotBlank(message = "Le nom est obligatoire") @Size(max = 50, message = "50 caractères maximum") String lastName,
            @NotBlank(message = "L'e-mail est obligatoire") @Email(message = "E-mail invalide")
            @Size(max = 100, message = "100 caractères maximum") String email,
            // Obligatoire à la création, facultatif à la modification (vide = inchangé).
            @Size(min = 8, max = 72, message = "Entre 8 et 72 caractères") String password,
            Long entrepriseId,
            @Size(max = 20, message = "20 caractères maximum") String telephone,
            @Size(max = 100, message = "100 caractères maximum") String ville,
            @Pattern(regexp = "ACTIF|INACTIF", message = "Statut invalide") String statut) {
    }

    public record Entreprise(long id, String nom, String secteur, String ville) {
    }

    public record EntrepriseRequest(
            @NotBlank(message = "Le nom est obligatoire") @Size(max = 100, message = "100 caractères maximum") String nom,
            @Size(max = 100, message = "100 caractères maximum") String secteur,
            @Size(max = 100, message = "100 caractères maximum") String ville) {
    }
}
