package com.formagest.formagest.backend.dto.response;

import java.util.List;

public record StatistiquesResponse(
    // KPIs globaux
    long   totalFormations,
    long   totalSessions,
    long   totalParticipants,
    long   totalInscrits,
    double tauxRemplissageMoyen,
    double tauxReussiteMoyen,
    double noteMoyenne,
    // Séries pour les graphiques
    List<MonthlyStatsResponse>  inscriptionsParMois,
    List<FormationStatsResponse> topFormations
) {}