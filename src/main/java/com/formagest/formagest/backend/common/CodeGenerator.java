package com.formagest.formagest.backend.common;

import java.text.Normalizer;
import java.time.LocalDate;
import java.util.Locale;
import java.util.Set;
import java.util.function.Predicate;

/**
 * Génération des codes métier :
 *  - formation : préfixe de 3 lettres + durée sur 3 chiffres (EXC-014, RGP-007)
 *  - session   : préfixe de la formation + mois et année sur 4 chiffres (EXC-1126)
 */
public final class CodeGenerator {

    private static final Set<String> STOPWORDS = Set.of(
            "DE", "DU", "DES", "LA", "LE", "LES", "UN", "UNE", "EN", "ET",
            "AU", "AUX", "POUR", "SUR", "A", "L", "D");

    private CodeGenerator() {}

    public static String prefix(String titre) {
        if (titre == null) {
            return "FOR";
        }
        String ascii = Normalizer.normalize(titre, Normalizer.Form.NFD)
                .replaceAll("\\p{M}", "")
                .toUpperCase(Locale.ROOT);
        for (String word : ascii.split("[^A-Z0-9]+")) {
            if (word.length() >= 3 && !STOPWORDS.contains(word)) {
                return word.substring(0, 3);
            }
        }
        String letters = ascii.replaceAll("[^A-Z]", "");
        return letters.length() >= 3 ? letters.substring(0, 3) : "FOR";
    }

    public static String formationCode(String titre, int dureeHeures, Predicate<String> exists) {
        String base = prefix(titre) + "-" + String.format("%03d", Math.min(dureeHeures, 999));
        return unique(base, exists);
    }

    public static String sessionCode(String formationCode, LocalDate dateDebut, Predicate<String> exists) {
        String prefix = formationCode != null && formationCode.contains("-")
                ? formationCode.substring(0, formationCode.indexOf('-'))
                : "SES";
        String base = prefix + "-" + String.format("%02d%02d",
                dateDebut.getMonthValue(), dateDebut.getYear() % 100);
        return unique(base, exists);
    }

    private static String unique(String base, Predicate<String> exists) {
        if (!exists.test(base)) {
            return base;
        }
        for (int i = 2; i < 1000; i++) {
            String candidate = base + "-" + i;
            if (!exists.test(candidate)) {
                return candidate;
            }
        }
        throw new IllegalStateException("Impossible de générer un code unique pour " + base);
    }
}
