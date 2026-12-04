package com.formagest.formagest.backend.common;

import java.util.Locale;

/** Petits utilitaires partagés par les modules Formations / Sessions / Formateurs / Participants. */
public final class GestionUtils {

    private GestionUtils() {}

    /** "excel" → "%excel%" ; vide → "%" (donc aucun filtre). Toujours non nul pour les requêtes JPQL. */
    public static String likePattern(String search) {
        if (search == null || search.isBlank()) {
            return "%";
        }
        return "%" + search.trim().toLowerCase(Locale.ROOT) + "%";
    }

    /** null → 0 (convention : 0 = « pas de filtre » dans les requêtes). */
    public static long orZero(Long value) {
        return value == null ? 0L : value;
    }

    public static String blankToNull(String s) {
        return s == null || s.isBlank() ? null : s.trim();
    }

    public static String nullToEmpty(String s) {
        return s == null ? "" : s.trim();
    }

    public static String fullName(String firstName, String lastName) {
        String f = firstName == null ? "" : firstName.trim();
        String l = lastName == null ? "" : lastName.trim();
        return (f + " " + l).trim();
    }

    public static String initials(String firstName, String lastName) {
        String f = firstName == null || firstName.isBlank() ? "" : firstName.trim().substring(0, 1);
        String l = lastName == null || lastName.isBlank() ? "" : lastName.trim().substring(0, 1);
        return (f + l).toUpperCase(Locale.ROOT);
    }
}
