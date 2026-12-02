package com.formagest.config;

/** Utilisateur authentifié, placé dans le contexte de sécurité par {@link JwtAuthFilter}. */
public record AuthUser(long id, String email, String role) {
}
