package com.formagest.formagest.backend.dto.response;

public record FormationStatsResponse(
    Long   formationId,
    String titre,
    String code,
    long   nbSessions,
    long   nbInscrits,
    double tauxRemplissage,
    double tauxReussite
) {}