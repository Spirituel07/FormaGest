package com.formagest.formagest.backend.mapper;

import com.formagest.formagest.backend.dto.response.SessionResponse;
import com.formagest.formagest.backend.model.Session;
import com.formagest.formagest.backend.model.enums.StatutInscription;
import com.formagest.formagest.backend.repository.InscriptionRepository;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;
import org.springframework.beans.factory.annotation.Autowired;

@Mapper(componentModel = "spring", uses = {
    FormationMapper.class,
    FormateurMapper.class
})
public abstract class SessionMapper {

    @Autowired
    private InscriptionRepository inscriptionRepository;

    @Mapping(target = "nbInscritsValides", ignore = true)
    protected abstract SessionResponse toResponseBase(Session session);

    public SessionResponse toResponse(Session session) {
        if (session == null) {
            return null;
        }

        SessionResponse response = toResponseBase(session);

        long nb = inscriptionRepository.countBySessionIdAndStatut(
            session.getId(),
            StatutInscription.VALIDEE
        );

        return new SessionResponse(
            response.id(),
            response.code(),
            response.formation(),
            response.formateur(),
            response.dateDebut(),
            response.dateFin(),
            response.heureDebut(),
            response.heureFin(),
            response.lieu(),
            response.salle(),
            response.capaciteMax(),
            (int) nb,
            response.statut(),
            response.seuilReussite(),
            response.createdAt()
        );
    }
}
