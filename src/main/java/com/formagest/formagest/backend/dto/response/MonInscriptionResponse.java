package com.formagest.formagest.backend.dto.response;

import com.formagest.formagest.backend.model.enums.ResultatEvaluation;
import com.formagest.formagest.backend.model.enums.StatutInscription;
import com.formagest.formagest.backend.model.enums.StatutSession;

import java.math.BigDecimal;
import java.time.LocalDate;

public record MonInscriptionResponse(
        Long id,
        Long sessionId,
        String sessionCode,
        String formationTitre,
        LocalDate dateDebut,
        LocalDate dateFin,
        String lieu,
        StatutSession sessionStatut,
        StatutInscription statut,
        ResultatEvaluation resultat,
        BigDecimal note,
        boolean annulable
) {}
