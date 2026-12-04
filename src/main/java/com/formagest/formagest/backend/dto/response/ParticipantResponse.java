package com.formagest.formagest.backend.dto.response;

import com.formagest.formagest.backend.common.GestionUtils;
import com.formagest.formagest.backend.model.enums.StatutParticipant;

public record ParticipantResponse(
        Long              id,
        Long              userId,
        String            firstName,
        String            lastName,
        String            email,
        Long              entrepriseId,
        String            entrepriseNom,
        String            telephone,
        String            ville,
        StatutParticipant statut,
        Long              nbFormations      // renseigné par le service (non mappé)
) {
    public String nomComplet() {
        return GestionUtils.fullName(firstName, lastName);
    }

    public String initiales() {
        return GestionUtils.initials(firstName, lastName);
    }

    public ParticipantResponse withNbFormations(Long nb) {
        return new ParticipantResponse(id, userId, firstName, lastName, email, entrepriseId,
                entrepriseNom, telephone, ville, statut, nb);
    }
}
