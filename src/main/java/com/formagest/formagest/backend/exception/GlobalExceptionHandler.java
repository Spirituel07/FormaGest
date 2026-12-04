package com.formagest.formagest.backend.exception;

import jakarta.servlet.http.HttpServletRequest;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.AuthenticationException;
import org.springframework.validation.FieldError;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;
import org.springframework.web.servlet.resource.NoResourceFoundException;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Intercepte TOUTES les exceptions levées par les @Controller et @RestController.
 * Principe S (SOLID) : la gestion des erreurs est centralisée ici,
 * les controllers ne gèrent aucune exception eux-mêmes.
 */
@RestControllerAdvice
@Slf4j
public class GlobalExceptionHandler {

    // ── 404 ──────────────────────────────────────────────────────
    @ExceptionHandler(ResourceNotFoundException.class)
    @ResponseStatus(HttpStatus.NOT_FOUND)
    public ErrorResponse handleNotFound(ResourceNotFoundException ex, HttpServletRequest req) {
        log.warn("[404] {} — {}", req.getRequestURI(), ex.getMessage());
        return ErrorResponse.of(404, "Not Found", ex.getMessage(), req.getRequestURI());
    }

    // ── 409 ──────────────────────────────────────────────────────
    @ExceptionHandler(ConflictException.class)
    @ResponseStatus(HttpStatus.CONFLICT)
    public ErrorResponse handleConflict(ConflictException ex, HttpServletRequest req) {
        log.warn("[409] {} — {}", req.getRequestURI(), ex.getMessage());
        return ErrorResponse.of(409, "Conflict", ex.getMessage(), req.getRequestURI());
    }

    // ── 400 (logique métier) ──────────────────────────────────────
    @ExceptionHandler(BadRequestException.class)
    @ResponseStatus(HttpStatus.BAD_REQUEST)
    public ErrorResponse handleBadRequest(BadRequestException ex, HttpServletRequest req) {
        return ErrorResponse.of(400, "Bad Request", ex.getMessage(), req.getRequestURI());
    }

    // ── 400 (validation @Valid) ───────────────────────────────────
    @ExceptionHandler(MethodArgumentNotValidException.class)
    @ResponseStatus(HttpStatus.BAD_REQUEST)
    public ErrorResponse handleValidation(MethodArgumentNotValidException ex, HttpServletRequest req) {
        Map<String, String> fieldErrors = new LinkedHashMap<>();
        for (FieldError fe : ex.getBindingResult().getFieldErrors()) {
            fieldErrors.putIfAbsent(fe.getField(), fe.getDefaultMessage());
        }
        log.debug("[400] Validation errors sur {} : {}", req.getRequestURI(), fieldErrors);
        return ErrorResponse.validation(fieldErrors, req.getRequestURI());
    }

    // ── 400 (mauvais type de paramètre URL) ──────────────────────
    @ExceptionHandler(MethodArgumentTypeMismatchException.class)
    @ResponseStatus(HttpStatus.BAD_REQUEST)
    public ErrorResponse handleTypeMismatch(MethodArgumentTypeMismatchException ex, HttpServletRequest req) {
        String msg = "Paramètre invalide : '" + ex.getName() + "' — valeur reçue : '" + ex.getValue() + "'";
        return ErrorResponse.of(400, "Bad Request", msg, req.getRequestURI());
    }

    // ── 403 (métier) ──────────────────────────────────────────────
    @ExceptionHandler(ForbiddenException.class)
    @ResponseStatus(HttpStatus.FORBIDDEN)
    public ErrorResponse handleForbidden(ForbiddenException ex, HttpServletRequest req) {
        return ErrorResponse.of(403, "Forbidden", ex.getMessage(), req.getRequestURI());
    }

    // ── 403 (Spring Security) ─────────────────────────────────────
    @ExceptionHandler(AccessDeniedException.class)
    @ResponseStatus(HttpStatus.FORBIDDEN)
    public ErrorResponse handleAccessDenied(AccessDeniedException ex, HttpServletRequest req) {
        return ErrorResponse.of(403, "Forbidden", "Accès refusé", req.getRequestURI());
    }

    // ── 401 (Spring Security) ─────────────────────────────────────
    @ExceptionHandler(AuthenticationException.class)
    @ResponseStatus(HttpStatus.UNAUTHORIZED)
    public ErrorResponse handleAuthentication(AuthenticationException ex, HttpServletRequest req) {
        return ErrorResponse.of(401, "Unauthorized",
                "Email ou mot de passe incorrect", req.getRequestURI());
    }
    // ── 404 (ressource statique inexistante) ─────────────────────
@ExceptionHandler(NoResourceFoundException.class)
@ResponseStatus(HttpStatus.NOT_FOUND)
public ErrorResponse handleNoResourceFound(
        NoResourceFoundException ex,
        HttpServletRequest req) {

    log.warn("[404] Ressource introuvable : {}", req.getRequestURI());

    return ErrorResponse.of(
            404,
            "Not Found",
            "Ressource introuvable",
            req.getRequestURI()
    );
}

    // ── 500 (catch-all) ───────────────────────────────────────────
    @ExceptionHandler(Exception.class)
    @ResponseStatus(HttpStatus.INTERNAL_SERVER_ERROR)
    public ErrorResponse handleAll(Exception ex, HttpServletRequest req) {
        log.error("[500] Erreur non gérée sur {} : {}", req.getRequestURI(), ex.getMessage(), ex);
        return ErrorResponse.of(500, "Internal Server Error",
                "Une erreur interne s'est produite", req.getRequestURI());
    }
}