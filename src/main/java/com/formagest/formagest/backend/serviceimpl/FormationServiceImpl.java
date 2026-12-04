package com.formagest.formagest.backend.serviceimpl;

import com.formagest.formagest.backend.common.CodeGenerator;
import com.formagest.formagest.backend.common.GestionUtils;
import com.formagest.formagest.backend.common.PageResponse;
import com.formagest.formagest.backend.dto.request.CreateFormationRequest;
import com.formagest.formagest.backend.dto.request.UpdateFormationRequest;
import com.formagest.formagest.backend.dto.response.FormationResponse;
import com.formagest.formagest.backend.exception.BadRequestException;
import com.formagest.formagest.backend.exception.ConflictException;
import com.formagest.formagest.backend.exception.ResourceNotFoundException;
import com.formagest.formagest.backend.mapper.FormationMapper;
import com.formagest.formagest.backend.model.Categorie;
import com.formagest.formagest.backend.model.Formateur;
import com.formagest.formagest.backend.model.Formation;
import com.formagest.formagest.backend.model.enums.StatutFormation;
import com.formagest.formagest.backend.repository.CategorieRepository;
import com.formagest.formagest.backend.repository.FormateurRepository;
import com.formagest.formagest.backend.repository.FormationRepository;
import com.formagest.formagest.backend.repository.GestionQueryRepository;
import com.formagest.formagest.backend.service.FormationService;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Arrays;
import java.util.List;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class FormationServiceImpl implements FormationService {

    private final FormationRepository   formationRepository;
    private final CategorieRepository   categorieRepository;
    private final FormateurRepository   formateurRepository;
    private final GestionQueryRepository queries;
    private final FormationMapper       mapper;

    @Override
    public PageResponse<FormationResponse> search(String search, Long categorieId, Long formateurId,
                                                  StatutFormation statut, Pageable pageable) {
        var statuts = statut == null ? Arrays.asList(StatutFormation.values()) : List.of(statut);
        return PageResponse.from(
                queries.searchFormations(GestionUtils.likePattern(search),
                                GestionUtils.orZero(categorieId), GestionUtils.orZero(formateurId),
                                statuts, pageable)
                        .map(mapper::toResponse));
    }

    @Override
    public List<FormationResponse> findAll() {
        return formationRepository.findAll(Sort.by(Sort.Direction.ASC, "titre"))
                .stream().map(mapper::toResponse).toList();
    }

    @Override
    public FormationResponse findById(Long id) {
        return mapper.toResponse(getOrThrow(id));
    }

    @Override
    @Transactional
    public FormationResponse create(CreateFormationRequest r) {
        Categorie categorie = categorieOrThrow(r.getCategorieId());
        Formateur formateur = formateurOrThrow(r.getFormateurId());
        String code = CodeGenerator.formationCode(r.getTitre(), r.getDureeHeures(),
                formationRepository::existsByCode);

        Formation formation = Formation.builder()
                .code(code)
                .titre(r.getTitre().trim())
                .description(r.getDescription().trim())
                .categorie(categorie)
                .niveau(r.getNiveau())
                .dureeHeures(r.getDureeHeures())
                .prixHt(r.getPrixHt())
                .format(r.getFormat())
                .statut(r.getStatut() == null ? StatutFormation.BROUILLON : r.getStatut())
                .formateur(formateur)
                .build();
        return mapper.toResponse(formationRepository.save(formation));
    }

    @Override
    @Transactional
    public FormationResponse update(Long id, UpdateFormationRequest r) {
        Formation formation = getOrThrow(id);
        formation.setTitre(r.getTitre().trim());
        formation.setDescription(r.getDescription().trim());
        formation.setCategorie(categorieOrThrow(r.getCategorieId()));
        formation.setNiveau(r.getNiveau());
        formation.setDureeHeures(r.getDureeHeures());
        formation.setPrixHt(r.getPrixHt());
        formation.setFormat(r.getFormat());
        formation.setFormateur(formateurOrThrow(r.getFormateurId()));
        if (r.getStatut() != null) {
            formation.setStatut(r.getStatut());
        }
        return mapper.toResponse(formationRepository.save(formation));
    }

    @Override
    @Transactional
    public FormationResponse updateStatut(Long id, StatutFormation statut) {
        Formation formation = getOrThrow(id);
        formation.setStatut(statut);
        return mapper.toResponse(formationRepository.save(formation));
    }

    @Override
    @Transactional
    public void delete(Long id) {
        Formation formation = getOrThrow(id);
        if (queries.countSessionsByFormation(id) > 0) {
            throw new ConflictException(
                    "Cette formation possède des sessions : suppression impossible. "
                  + "Passez-la en brouillon pour la retirer du catalogue.");
        }
        formationRepository.delete(formation);
    }

    @Override
    public long countAll() {
        return formationRepository.count();
    }

    @Override
    public long countByStatut(StatutFormation statut) {
        return formationRepository.countByStatut(statut);
    }

    // ── internes ─────────────────────────────────────────────
    private Formation getOrThrow(Long id) {
        return formationRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Formation", id));
    }

    private Categorie categorieOrThrow(Long id) {
        return categorieRepository.findById(id)
                .orElseThrow(() -> new BadRequestException("Catégorie introuvable"));
    }

    private Formateur formateurOrThrow(Long id) {
        return formateurRepository.findById(id)
                .orElseThrow(() -> new BadRequestException("Formateur introuvable"));
    }
}
