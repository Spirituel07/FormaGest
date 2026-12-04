package com.formagest.formagest.backend.mapper;

import com.formagest.formagest.backend.dto.response.ParticipantResponse;
import com.formagest.formagest.backend.model.Participant;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;

@Mapper(componentModel = "spring")
public interface ParticipantMapper {

    /** nbFormations est renseigné ensuite par le service (ParticipantResponse#withNbFormations). */
    @Mapping(target = "userId",        source = "user.id")
    @Mapping(target = "firstName",     source = "user.firstName")
    @Mapping(target = "lastName",      source = "user.lastName")
    @Mapping(target = "email",         source = "user.email")
    @Mapping(target = "entrepriseId",  source = "entreprise.id")
    @Mapping(target = "entrepriseNom", source = "entreprise.nom")
    @Mapping(target = "nbFormations",  ignore = true)
    ParticipantResponse toResponse(Participant participant);
}
