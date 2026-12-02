package com.formagest.formagest.backend.dto.response;

import com.formagest.formagest.backend.model.enums.ResultatEvaluation;

import java.math.BigDecimal;
import java.time.LocalDateTime;

public record EvaluationResponse(
    Long    inscriptionId,
    String  participantNom,
    BigDecimal note,
    ResultatEvaluation resultat,
    String  commentaire,
    LocalDateTime dateEvaluation
) {}
