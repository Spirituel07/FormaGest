package com.formagest.formagest.backend.service;

import com.formagest.formagest.backend.common.PageResponse;
import com.formagest.formagest.backend.dto.request.CreateFormationRequest;
import com.formagest.formagest.backend.dto.request.UpdateFormationRequest;
import com.formagest.formagest.backend.dto.response.FormationResponse;
import com.formagest.formagest.backend.model.enums.StatutFormation;
import org.springframework.data.domain.Pageable;

import java.util.List;

public interface FormationService {

    PageResponse<FormationResponse> search(String search, Long categorieId, Long formateurId,
                                           StatutFormation statut, Pageable pageable);

    /** Toutes les formations (listes déroulantes). */
    List<FormationResponse> findAll();

    FormationResponse findById(Long id);

    FormationResponse create(CreateFormationRequest request);

    FormationResponse update(Long id, UpdateFormationRequest request);

    FormationResponse updateStatut(Long id, StatutFormation statut);

    void delete(Long id);

    /** Compteurs des onglets : toutes / publiées / brouillons (indépendants des filtres). */
    long countAll();

    long countByStatut(StatutFormation statut);
}
