package com.formagest.formagest.backend.mapper;

import com.formagest.formagest.backend.dto.response.InscriptionResponse;
import com.formagest.formagest.backend.model.Inscription;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;

@Mapper(componentModel = "spring")
public interface InscriptionMapper {

    @Mapping(target = "participantId",    source = "participant.id")
    @Mapping(target = "participantNom",   expression = "java(i.getParticipant().getUser().getFirstName() + ' ' + i.getParticipant().getUser().getLastName())")
    @Mapping(target = "participantEmail", source = "participant.user.email")
    @Mapping(target = "entrepriseNom",    source = "participant.entreprise.nom")
    @Mapping(target = "sessionId",        source = "session.id")
    @Mapping(target = "sessionCode",      source = "session.code")
    @Mapping(target = "formationTitre",   source = "session.formation.titre")
    @Mapping(target = "sessionDateDebut", source = "session.dateDebut")
    @Mapping(target = "sessionDateFin",   source = "session.dateFin")
    @Mapping(target = "sessionLieu",      source = "session.lieu")
    InscriptionResponse toResponse(Inscription i);
}