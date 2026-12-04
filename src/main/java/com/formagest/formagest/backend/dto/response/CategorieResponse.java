package com.formagest.formagest.backend.dto.response;

public record CategorieResponse(
        Long   id,
        String nom,
        String description,
        String couleur
) {}
