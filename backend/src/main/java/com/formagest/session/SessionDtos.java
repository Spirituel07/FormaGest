package com.formagest.session;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;

public final class SessionDtos {

    private SessionDtos() {
    }

    public record Session(
            long id, String code, long formationId, String formationTitre, String formationCode,
            Long formateurId, String formateurNom,
            LocalDate dateDebut, LocalDate dateFin, LocalTime heureDebut, LocalTime heureFin,
            String lieu, String salle, int capaciteMax, int inscrits, String statut, int seuilReussite) {
    }

    public record Stats(long sessions, long participantsInscrits, long placesDisponibles) {
    }

    public record TabCounts(long toutes, long enCours, long aVenir, long terminees) {
    }

    public record SessionPage(List<Session> items, long total, int page, int size, Stats stats, TabCounts tabs) {
    }

    public record Request(
            @NotNull(message = "La formation est obligatoire") Long formationId,
            Long formateurId,
            @NotNull(message = "La date de début est obligatoire") LocalDate dateDebut,
            @NotNull(message = "La date de fin est obligatoire") LocalDate dateFin,
            LocalTime heureDebut,
            LocalTime heureFin,
            @Size(max = 200, message = "200 caractères maximum") String lieu,
            @Size(max = 100, message = "100 caractères maximum") String salle,
            @NotNull(message = "La capacité est obligatoire")
            @Min(value = 1, message = "La capacité doit être supérieure à 0") Integer capaciteMax,
            @Pattern(regexp = "A_VENIR|EN_COURS|CONFIRMEE|TERMINEE|ANNULEE", message = "Statut invalide") String statut,
            @Min(value = 0, message = "Entre 0 et 20") @Max(value = 20, message = "Entre 0 et 20") Integer seuilReussite) {
    }

    public record StatutRequest(
            @NotBlank @Pattern(regexp = "A_VENIR|EN_COURS|CONFIRMEE|TERMINEE|ANNULEE", message = "Statut invalide") String statut) {
    }
}
