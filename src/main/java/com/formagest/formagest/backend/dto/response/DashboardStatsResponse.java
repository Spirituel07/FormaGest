package com.formagest.formagest.backend.dto.response;

public record DashboardStatsResponse(
    long nbFormations,
    long nbSessions,
    long nbParticipants,
    long nbInscritsValides,
    long nbInscriptionsEnAttente,
    long nbAttestationsAEnvoyer,
    double tauxRemplissageMoyen,  // en %
    double tauxReussiteMoyen       // en %
) {}