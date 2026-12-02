package com.formagest.formagest.backend.service;

import com.formagest.formagest.backend.common.PageResponse;
import com.formagest.formagest.backend.dto.request.CreateInscriptionRequest;
import com.formagest.formagest.backend.dto.response.InscriptionResponse;
import com.formagest.formagest.backend.model.enums.StatutInscription;
import org.springframework.data.domain.Pageable;

import java.util.List;

public interface InscriptionService {

    PageResponse<InscriptionResponse> findAll(Pageable pageable);

    PageResponse<InscriptionResponse> filter(
        StatutInscription statut,
        Long sessionId,
        Long participantId,
        Pageable pageable
    );

    InscriptionResponse findById(Long id);

    List<InscriptionResponse> findBySession(Long sessionId);

    InscriptionResponse create(CreateInscriptionRequest request);

    InscriptionResponse valider(Long id, Long adminId);

    InscriptionResponse annuler(Long id, String motif);
}