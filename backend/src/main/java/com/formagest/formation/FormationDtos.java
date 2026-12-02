package com.formagest.formation;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

import java.math.BigDecimal;
import java.util.List;

public final class FormationDtos {

    private FormationDtos() {
    }

    public record Formation(
            long id, String code, String titre, String description,
            Long categorieId, String categorieNom, String niveau,
            int dureeHeures, BigDecimal prixHt, String format, String statut,
            Long formateurId, String formateurNom, String formateurSpecialite) {
    }

    public record Counts(long toutes, long publiees, long brouillons) {
    }

    public record FormationPage(List<Formation> items, long total, int page, int size, Counts counts) {
    }

    public record Request(
            @NotBlank(message = "Le titre est obligatoire")
            @Size(max = 200, message = "200 caractères maximum") String titre,
            @NotBlank(message = "La description est obligatoire") String description,
            @NotNull(message = "La catégorie est obligatoire") Long categorieId,
            @Pattern(regexp = "FONDAMENTAUX|PERFECTIONNEMENT|EXPERT", message = "Niveau invalide") String niveau,
            @NotNull(message = "La durée est obligatoire")
            @Min(value = 1, message = "La durée doit être supérieure à 0")
            @Max(value = 999, message = "999 heures maximum") Integer dureeHeures,
            @NotNull(message = "Le prix est obligatoire")
            @DecimalMin(value = "0.0", message = "Le prix doit être positif ou nul") BigDecimal prixHt,
            @NotBlank(message = "Le format est obligatoire")
            @Pattern(regexp = "PRESENTIEL|DISTANCE|HYBRIDE", message = "Format invalide") String format,
            @NotNull(message = "Le formateur référent est obligatoire") Long formateurId,
            @Pattern(regexp = "PUBLIEE|BROUILLON", message = "Statut invalide") String statut) {
    }

    public record StatutRequest(
            @NotBlank @Pattern(regexp = "PUBLIEE|BROUILLON", message = "Statut invalide") String statut) {
    }
}
