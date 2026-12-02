package com.formagest.formagest.backend.dto.response;

public record MonthlyStatsResponse(
    int    mois,
    int    annee,
    String label,   // "Jan", "Fév"...
    long   nbInscriptions
) {}