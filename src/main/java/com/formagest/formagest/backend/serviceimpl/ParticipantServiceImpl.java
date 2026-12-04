package com.formagest.formagest.backend.serviceimpl;

import com.formagest.formagest.backend.common.GestionUtils;
import com.formagest.formagest.backend.common.PageResponse;
import com.formagest.formagest.backend.dto.request.CreateParticipantRequest;
import com.formagest.formagest.backend.dto.request.UpdateParticipantRequest;
import com.formagest.formagest.backend.dto.response.ParticipantDossierResponse;
import com.formagest.formagest.backend.dto.response.ParticipantResponse;
import com.formagest.formagest.backend.exception.BadRequestException;
import com.formagest.formagest.backend.exception.ConflictException;
import com.formagest.formagest.backend.exception.ResourceNotFoundException;
import com.formagest.formagest.backend.mapper.ParticipantMapper;
import com.formagest.formagest.backend.model.Entreprise;
import com.formagest.formagest.backend.model.Evaluation;
import com.formagest.formagest.backend.model.Participant;
import com.formagest.formagest.backend.model.User;
import com.formagest.formagest.backend.model.enums.Role;
import com.formagest.formagest.backend.model.enums.StatutInscription;
import com.formagest.formagest.backend.model.enums.StatutParticipant;
import com.formagest.formagest.backend.repository.EntrepriseRepository;
import com.formagest.formagest.backend.repository.GestionQueryRepository;
import com.formagest.formagest.backend.repository.ParticipantRepository;
import com.formagest.formagest.backend.repository.UserRepository;
import com.formagest.formagest.backend.service.ParticipantService;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Arrays;
import java.util.List;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class ParticipantServiceImpl implements ParticipantService {

    private final ParticipantRepository  participantRepository;
    private final EntrepriseRepository   entrepriseRepository;
    private final UserRepository         userRepository;
    private final GestionQueryRepository queries;
    private final ParticipantMapper      mapper;
    private final PasswordEncoder        passwordEncoder;

    @Override
    public PageResponse<ParticipantResponse> search(String search, Long entrepriseId,
                                                    StatutParticipant statut, Pageable pageable) {
        var statuts = statut == null ? Arrays.asList(StatutParticipant.values()) : List.of(statut);
        return PageResponse.from(
                queries.searchParticipants(GestionUtils.likePattern(search),
                                GestionUtils.orZero(entrepriseId), statuts, pageable)
                        .map(this::enrich));
    }

    @Override
    public List<ParticipantResponse> findAll() {
        return participantRepository.findAll().stream().map(mapper::toResponse).toList();
    }

    @Override
    public ParticipantResponse findById(Long id) {
        return enrich(getOrThrow(id));
    }

    @Override
    public ParticipantDossierResponse dossier(Long id) {
        Participant participant = getOrThrow(id);
        List<ParticipantDossierResponse.HistoriqueLigne> historique = queries
                .findHistoriqueParticipant(id, StatutInscription.ANNULEE, PageRequest.of(0, 20))
                .stream()
                .map(i -> {
                    Evaluation ev = i.getEvaluation();
                    return new ParticipantDossierResponse.HistoriqueLigne(
                            i.getSession().getId(), i.getSession().getFormation().getTitre(),
                            i.getSession().getDateDebut(), i.getSession().getDateFin(),
                            i.getSession().getStatut(), i.getStatut(),
                            ev == null ? null : ev.getResultat(),
                            ev == null ? null : ev.getNote());
                })
                .toList();
        return new ParticipantDossierResponse(enrich(participant), historique);
    }

    @Override
    @Transactional
    public ParticipantResponse create(CreateParticipantRequest r) {
        if (r.getPassword() == null || r.getPassword().isBlank()) {
            throw new BadRequestException("Le mot de passe provisoire est obligatoire");
        }
        String email = r.getEmail().trim().toLowerCase();
        if (userRepository.existsByEmail(email)) {
            throw new ConflictException("Cet e-mail est déjà utilisé");
        }
        Entreprise entreprise = entrepriseOrNull(r.getEntrepriseId());
        StatutParticipant statut = r.getStatut() == null ? StatutParticipant.ACTIF : r.getStatut();

        User user = userRepository.save(User.builder()
                .firstName(r.getFirstName().trim())
                .lastName(r.getLastName().trim())
                .email(email)
                .password(passwordEncoder.encode(r.getPassword()))
                .role(Role.APPRENANT)
                .enabled(statut == StatutParticipant.ACTIF)
                .build());

        Participant participant = participantRepository.save(Participant.builder()
                .user(user)
                .entreprise(entreprise)
                .telephone(GestionUtils.blankToNull(r.getTelephone()))
                .ville(GestionUtils.blankToNull(r.getVille()))
                .statut(statut)
                .build());
        return enrich(participant);
    }

    @Override
    @Transactional
    public ParticipantResponse update(Long id, UpdateParticipantRequest r) {
        Participant participant = getOrThrow(id);
        User user = participant.getUser();

        String email = r.getEmail().trim().toLowerCase();
        userRepository.findByEmail(email).ifPresent(other -> {
            if (!other.getId().equals(user.getId())) {
                throw new ConflictException("Cet e-mail est déjà utilisé");
            }
        });
        StatutParticipant statut = r.getStatut() == null ? participant.getStatut() : r.getStatut();

        user.setFirstName(r.getFirstName().trim());
        user.setLastName(r.getLastName().trim());
        user.setEmail(email);
        user.setEnabled(statut == StatutParticipant.ACTIF);   // un participant inactif ne peut plus se connecter
        if (r.getPassword() != null && !r.getPassword().isBlank()) {
            user.setPassword(passwordEncoder.encode(r.getPassword()));
        }
        userRepository.save(user);

        participant.setEntreprise(entrepriseOrNull(r.getEntrepriseId()));
        participant.setTelephone(GestionUtils.blankToNull(r.getTelephone()));
        participant.setVille(GestionUtils.blankToNull(r.getVille()));
        participant.setStatut(statut);
        return enrich(participantRepository.save(participant));
    }

    @Override
    @Transactional
    public void delete(Long id) {
        Participant participant = getOrThrow(id);
        if (queries.countAllInscriptionsByParticipant(id) > 0) {
            throw new ConflictException(
                    "Ce participant a des inscriptions : passez-le en inactif plutôt que de le supprimer.");
        }
        User user = participant.getUser();
        participantRepository.delete(participant);
        participantRepository.flush();
        userRepository.delete(user);
    }

    // ── internes ─────────────────────────────────────────────
    private Participant getOrThrow(Long id) {
        return participantRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Participant", id));
    }

    private Entreprise entrepriseOrNull(Long id) {
        if (id == null) {
            return null;
        }
        return entrepriseRepository.findById(id)
                .orElseThrow(() -> new BadRequestException("Entreprise introuvable"));
    }

    private ParticipantResponse enrich(Participant p) {
        return mapper.toResponse(p).withNbFormations(
                queries.countInscriptionsByParticipant(p.getId(), StatutInscription.VALIDEE));
    }
}
