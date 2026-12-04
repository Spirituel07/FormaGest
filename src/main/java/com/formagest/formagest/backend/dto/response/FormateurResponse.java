package com.formagest.formagest.backend.dto.response;

import com.formagest.formagest.backend.common.GestionUtils;
import com.formagest.formagest.backend.model.enums.Disponibilite;

import java.time.LocalDate;

public record FormateurResponse(
        Long           id,
        Long           userId,
        String         firstName,
        String         lastName,
        String         email,
        String         specialite,
        String         telephone,
        Disponibilite  disponibilite,
        Long           nbFormations,          // renseigné par le service (non mappé)
        ProchaineSession prochaineSession     // renseignée par le service (non mappée)
) {
    public record ProchaineSession(Long id, String titre, LocalDate dateDebut, LocalDate dateFin, String lieu) {}

    public String nomComplet() {
        return GestionUtils.fullName(firstName, lastName);
    }

    public String initiales() {
        return GestionUtils.initials(firstName, lastName);
    }

    public FormateurResponse withStats(Long nbFormations, ProchaineSession prochaineSession) {
        return new FormateurResponse(id, userId, firstName, lastName, email, specialite, telephone,
                disponibilite, nbFormations, prochaineSession);
    }
}
