package com.formagest.common;

import org.junit.jupiter.api.Test;

import java.time.LocalDate;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;

class CodesTest {

    @Test
    void prefixIgnoresStopwordsAndAccents() {
        assertEquals("EXC", Codes.prefix("Excel avancé"));
        assertEquals("GES", Codes.prefix("Gestion de projet agile"));
        assertEquals("RGP", Codes.prefix("RGPD au quotidien"));
        assertEquals("PRI", Codes.prefix("Prise de parole en public"));
        assertEquals("FOR", Codes.prefix("  "));
    }

    @Test
    void formationCodeUsesDurationAndStaysUnique() {
        assertEquals("EXC-014", Codes.formationCode("Excel avancé", 14, c -> false));
        assertEquals("EXC-014-2", Codes.formationCode("Excel avancé", 14, Set.of("EXC-014")::contains));
    }

    @Test
    void sessionCodeUsesMonthAndYear() {
        assertEquals("EXC-1126", Codes.sessionCode("EXC-014", LocalDate.of(2026, 11, 9), c -> false));
        assertEquals("AGI-0926", Codes.sessionCode("AGI-014", LocalDate.of(2026, 9, 15), c -> false));
    }
}
