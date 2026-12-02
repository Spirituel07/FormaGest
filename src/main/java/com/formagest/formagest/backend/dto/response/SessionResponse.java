package com.formagest.formagest.backend.dto.response;

import com.formagest.formagest.backend.model.enums.StatutSession;
import java.time.LocalDate;
import java.time.LocalTime;
import java.time.LocalDateTime;

public record SessionResponse(
    Long id,
    String code,
    FormationResponse formation,
    FormateurResponse formateur,
    LocalDate dateDebut,
    LocalDate dateFin,
    LocalTime heureDebut,
    LocalTime heureFin,
    String lieu,
    String salle,
    Integer capaciteMax,
    Integer nbInscritsValides,
    StatutSession statut,
    Integer seuilReussite,
    LocalDateTime createdAt
) {}
