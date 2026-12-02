package com.formagest.formagest.backend.dto.response;

import com.formagest.formagest.backend.model.enums.StatutInscription;
import java.time.LocalDate;
import java.time.LocalDateTime;

// Record plat — évite les dépendances circulaires avec les mappers du binôme
public record InscriptionResponse(
    Long id,
    // Participant (binôme M2)
    Long participantId,
    String participantNom,
    String participantEmail,
    String entrepriseNom,
    // Session (ton M4)
    Long sessionId,
    String sessionCode,
    String formationTitre,
    LocalDate sessionDateDebut,
    LocalDate sessionDateFin,
    String sessionLieu,
    // Inscription
    LocalDateTime dateInscription,
    StatutInscription statut,
    LocalDateTime dateValidation,
    String notes
) {}