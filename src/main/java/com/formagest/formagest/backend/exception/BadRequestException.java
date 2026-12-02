package com.formagest.formagest.backend.exception;

/**
 * Levée quand la requête est sémantiquement invalide
 * (hors du périmètre de @Valid).
 * → HTTP 400 Bad Request
 */
public class BadRequestException extends RuntimeException {

    public BadRequestException(String message) {
        super(message);
    }
}
