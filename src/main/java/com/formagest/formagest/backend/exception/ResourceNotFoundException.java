package com.formagest.formagest.backend.exception;
public class ResourceNotFoundException extends RuntimeException {

    public ResourceNotFoundException(String message) {
        super(message);
    }

    /** Constructeur pratique : "Formation introuvable avec l'id : 42" */
    public ResourceNotFoundException(String resource, Long id) {
        super(resource + " introuvable avec l'id : " + id);
    }

    public ResourceNotFoundException(String resource, String field, String value) {
        super(resource + " introuvable avec " + field + " : " + value);
    }
}