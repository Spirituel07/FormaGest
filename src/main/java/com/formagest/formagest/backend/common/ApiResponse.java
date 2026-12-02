package com.formagest.formagest.backend.common;

import java.time.LocalDateTime;

/**
 * Wrapper uniforme pour toutes les réponses JSON de l'API.
 * Principe S (SOLID) : une seule responsabilité — encapsuler la réponse.
 */
public record ApiResponse<T>(
        boolean       success,
        String        message,
        T             data,
        LocalDateTime timestamp
) {
    /** Réponse succès avec données */
    public static <T> ApiResponse<T> ok(T data) {
        return new ApiResponse<>(true, "Succès", data, LocalDateTime.now());
    }

    /** Réponse succès avec message personnalisé */
    public static <T> ApiResponse<T> ok(String message, T data) {
        return new ApiResponse<>(true, message, data, LocalDateTime.now());
    }

    /** Réponse erreur */
    public static <T> ApiResponse<T> error(String message) {
        return new ApiResponse<>(false, message, null, LocalDateTime.now());
    }
}
