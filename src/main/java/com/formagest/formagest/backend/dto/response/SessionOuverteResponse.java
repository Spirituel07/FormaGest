package com.formagest.formagest.backend.dto.response;

import com.formagest.formagest.backend.model.enums.FormatFormation;
import com.formagest.formagest.backend.model.enums.StatutInscription;

import java.math.BigDecimal;
import java.time.LocalDate;

/** Session ouverte aux inscriptions, vue par un apprenant. monStatut = null si pas encore inscrit. */
public record SessionOuverteResponse(
        Long id,
        String code,
        String formationTitre,
        String categorieNom,
        Integer dureeHeures,
        BigDecimal prixHt,
        FormatFormation format,
        LocalDate dateDebut,
        LocalDate dateFin,
        String lieu,
        int placesRestantes,
        StatutInscription monStatut
) {}
