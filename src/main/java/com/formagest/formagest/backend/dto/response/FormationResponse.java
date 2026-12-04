package com.formagest.formagest.backend.dto.response;

import com.formagest.formagest.backend.model.enums.FormatFormation;
import com.formagest.formagest.backend.model.enums.NiveauFormation;
import com.formagest.formagest.backend.model.enums.StatutFormation;

import java.math.BigDecimal;

public record FormationResponse(
        Long             id,
        String           code,
        String           titre,
        String           description,
        Long             categorieId,
        String           categorieNom,
        String           categorieCouleur,
        NiveauFormation  niveau,
        Integer          dureeHeures,
        BigDecimal       prixHt,
        FormatFormation  format,
        StatutFormation  statut,
        Long             formateurId,
        String           formateurNom,
        String           formateurSpecialite
) {}
