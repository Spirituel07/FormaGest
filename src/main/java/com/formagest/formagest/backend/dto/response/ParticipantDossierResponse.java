package com.formagest.formagest.backend.dto.response;

import com.formagest.formagest.backend.model.enums.ResultatEvaluation;
import com.formagest.formagest.backend.model.enums.StatutInscription;
import com.formagest.formagest.backend.model.enums.StatutSession;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

public record ParticipantDossierResponse(
        ParticipantResponse participant,
        List<HistoriqueLigne> historique
) {
    public record HistoriqueLigne(Long sessionId, String formationTitre, LocalDate dateDebut,
                                  LocalDate dateFin, StatutSession sessionStatut,
                                  StatutInscription inscriptionStatut,
                                  ResultatEvaluation resultat, BigDecimal note) {}
}
