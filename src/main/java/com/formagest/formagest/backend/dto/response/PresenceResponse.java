package com.formagest.formagest.backend.dto.response;

import java.time.LocalDateTime;

public record PresenceResponse(
    Long   inscriptionId,
    String participantNom,
    String participantEmail,
    String entrepriseNom,
    boolean present,
    String  justification,
    LocalDateTime dateSaisie
) {}