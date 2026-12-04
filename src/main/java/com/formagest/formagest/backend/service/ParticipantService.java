package com.formagest.formagest.backend.service;

import com.formagest.formagest.backend.common.PageResponse;
import com.formagest.formagest.backend.dto.request.CreateParticipantRequest;
import com.formagest.formagest.backend.dto.request.UpdateParticipantRequest;
import com.formagest.formagest.backend.dto.response.ParticipantDossierResponse;
import com.formagest.formagest.backend.dto.response.ParticipantResponse;
import com.formagest.formagest.backend.model.enums.StatutParticipant;
import org.springframework.data.domain.Pageable;

import java.util.List;

public interface ParticipantService {

    PageResponse<ParticipantResponse> search(String search, Long entrepriseId,
                                             StatutParticipant statut, Pageable pageable);

    /** Tous les participants (listes déroulantes, ex. formulaire d'inscription). */
    List<ParticipantResponse> findAll();

    ParticipantResponse findById(Long id);

    ParticipantDossierResponse dossier(Long id);

    ParticipantResponse create(CreateParticipantRequest request);

    ParticipantResponse update(Long id, UpdateParticipantRequest request);

    void delete(Long id);
}
