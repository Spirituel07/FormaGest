package com.formagest.formagest.backend.serviceimpl;

import com.formagest.formagest.backend.common.GestionUtils;
import com.formagest.formagest.backend.dto.request.CreateEntrepriseRequest;
import com.formagest.formagest.backend.dto.response.EntrepriseResponse;
import com.formagest.formagest.backend.exception.ConflictException;
import com.formagest.formagest.backend.mapper.EntrepriseMapper;
import com.formagest.formagest.backend.model.Entreprise;
import com.formagest.formagest.backend.repository.EntrepriseRepository;
import com.formagest.formagest.backend.service.EntrepriseService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class EntrepriseServiceImpl implements EntrepriseService {

    private final EntrepriseRepository entrepriseRepository;
    private final EntrepriseMapper mapper;

    @Override
    public List<EntrepriseResponse> findAll() {
        return mapper.toResponseList(entrepriseRepository.findAllByOrderByNomAsc());
    }

    @Override
    @Transactional
    public EntrepriseResponse create(CreateEntrepriseRequest request) {
        String nom = request.getNom().trim();
        if (entrepriseRepository.existsByNomIgnoreCase(nom)) {
            throw new ConflictException("Cette entreprise existe déjà");
        }
        Entreprise entreprise = Entreprise.builder()
                .nom(nom)
                .secteur(GestionUtils.blankToNull(request.getSecteur()))
                .ville(GestionUtils.blankToNull(request.getVille()))
                .build();
        return mapper.toResponse(entrepriseRepository.save(entreprise));
    }
}
