package com.formagest.formagest.backend.exception;

/**
 * Levée quand un doublon est détecté (email existant, code déjà utilisé...).
 * → HTTP 409 Conflict
 */
public class ConflictException extends RuntimeException {

    public ConflictException(String message) {
        super(message);
    }
}