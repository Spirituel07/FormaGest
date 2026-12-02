package com.formagest.formagest.backend.exception;

import java.time.LocalDateTime;
import java.util.Map;

/**
 * Structure JSON retournée au client en cas d'erreur.
 * Toutes les erreurs ont le même format — cohérence de l'API.
 */
public record ErrorResponse(
        int                 status,
        String              error,
        String              message,
        String              path,
        LocalDateTime       timestamp,
        Map<String, String> validationErrors   // rempli uniquement pour les erreurs @Valid
) {
    /** Erreur simple sans détail de validation */
    public static ErrorResponse of(int status, String error, String message, String path) {
        return new ErrorResponse(status, error, message, path, LocalDateTime.now(), null);
    }

    /** Erreur de validation avec détail champ par champ */
    public static ErrorResponse validation(Map<String, String> errors, String path) {
        return new ErrorResponse(
                400, "Validation Failed", "Données invalides",
                path, LocalDateTime.now(), errors
        );
    }
}
