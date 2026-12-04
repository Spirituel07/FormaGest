package com.formagest.formagest.backend.dto.response;

import com.formagest.formagest.backend.model.enums.StatutSession;

import java.time.LocalDate;
import java.util.List;

public record FormateurDetailResponse(
        FormateurResponse formateur,
        List<SessionLigne> sessions
) {
    public record SessionLigne(Long id, String code, String titre, LocalDate dateDebut,
                               LocalDate dateFin, String lieu, StatutSession statut) {}
}
