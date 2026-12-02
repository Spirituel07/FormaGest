package com.formagest.formagest.backend.mapper;

import com.formagest.formagest.backend.dto.response.SessionResponse;
import com.formagest.formagest.backend.model.Session;
import com.formagest.formagest.backend.repository.InscriptionRepository;
import com.formagest.formagest.backend.model.enums.StatutInscription;
import org.mapstruct.*;
import org.springframework.beans.factory.annotation.Autowired;

@Mapper(componentModel = "spring", uses = {FormationMapper.class, FormateurMapper.class})
public abstract class SessionMapper {

    @Autowired
    private InscriptionRepository inscriptionRepository;

    @Mapping(target = "nbInscritsValides", ignore = true)
    public abstract SessionResponse toResponse(Session session);

    @AfterMapping
    protected void setNbInscrits(Session session, @MappingTarget SessionResponse.Builder builder) {
        long nb = inscriptionRepository.countBySessionIdAndStatut(
            session.getId(), StatutInscription.VALIDEE);
        builder.nbInscritsValides((int) nb);
    }
}