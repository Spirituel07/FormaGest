package com.formagest.formagest.backend.dto.response;

public record EntrepriseResponse(
        Long   id,
        String nom,
        String secteur,
        String ville
) {}
