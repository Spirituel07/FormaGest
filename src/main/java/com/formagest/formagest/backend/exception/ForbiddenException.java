package com.formagest.formagest.backend.exception;

/**
 * Levée quand l'utilisateur authentifié n'a pas les droits nécessaires.
 * → HTTP 403 Forbidden
 */
public class ForbiddenException extends RuntimeException {

    public ForbiddenException(String message) {
        super(message);
    }
}