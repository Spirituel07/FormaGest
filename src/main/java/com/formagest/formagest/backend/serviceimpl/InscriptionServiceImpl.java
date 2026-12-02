package com.formagest.formagest.backend.serviceimpl;

import com.formagest.formagest.backend.common.PageResponse;
import com.formagest.formagest.backend.dto.request.CreateInscriptionRequest;
import com.formagest.formagest.backend.dto.response.InscriptionResponse;
import com.formagest.formagest.backend.exception.BadRequestException;
import com.formagest.formagest.backend.exception.ConflictException;
import com.formagest.formagest.backend.exception.ResourceNotFoundException;
import com.formagest.formagest.backend.mapper.InscriptionMapper;
import com.formagest.formagest.backend.model.Inscription;
import com.formagest.formagest.backend.model.enums.StatutInscription;
import com.formagest.formagest.backend.model.enums.StatutSession;
import com.formagest.formagest.backend.repository.InscriptionRepository;
import com.formagest.formagest.backend.repository.ParticipantRepository;
import com.formagest.formagest.backend.repository.SessionRepository;
import com.formagest.formagest.backend.repository.UserRepository;
import com.formagest.formagest.backend.service.InscriptionService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;

@Service
@RequiredArgsConstructor
@Slf4j
@Transactional(readOnly = true)
public class InscriptionServiceImpl implements InscriptionService {

    private final InscriptionRepository inscriptionRepository;
    private final ParticipantRepository  participantRepository;
    private final SessionRepository      sessionRepository;
    private final UserRepository         userRepository;
    private final InscriptionMapper      mapper;

    @Override
    public PageResponse<InscriptionResponse> findAll(Pageable pageable) {
        return PageResponse.from(inscriptionRepository.findAll(pageable).map(mapper::toResponse));
    }

    @Override
    public PageResponse<InscriptionResponse> filter(
            StatutInscription statut, Long sessionId, Long participantId, Pageable pageable) {
        return PageResponse.from(
            inscriptionRepository.filter(statut, sessionId, participantId, pageable)
                .map(mapper::toResponse));
    }

    @Override
    public InscriptionResponse findById(Long id) {
        return inscriptionRepository.findById(id)
            .map(mapper::toResponse)
            .orElseThrow(() -> new ResourceNotFoundException("Inscription", id));
    }

    @Override
    public List<InscriptionResponse> findBySession(Long sessionId) {
        return inscriptionRepository.findBySessionIdOrderByDateInscription(sessionId)
            .stream().map(mapper::toResponse).toList();
    }

    @Override
    @Transactional
    public InscriptionResponse create(CreateInscriptionRequest req) {
        // 1. Vérifier doublon
        if (inscriptionRepository.existsByParticipantIdAndSessionId(
                req.getParticipantId(), req.getSessionId())) {
            throw new ConflictException("Ce participant est déjà inscrit à cette session.");
        }

        var participant = participantRepository.findById(req.getParticipantId())
            .orElseThrow(() -> new ResourceNotFoundException("Participant", req.getParticipantId()));

        var session = sessionRepository.findById(req.getSessionId())
            .orElseThrow(() -> new ResourceNotFoundException("Session", req.getSessionId()));

        // 2. Vérifier que la session accepte encore des inscriptions
        if (session.getStatut() == StatutSession.TERMINEE
                || session.getStatut() == StatutSession.ANNULEE) {
            throw new BadRequestException("Cette session n'accepte plus de nouvelles inscriptions.");
        }

        // 3. Vérifier la capacité
        long inscritsValides = inscriptionRepository.countBySessionIdAndStatut(
            session.getId(), StatutInscription.VALIDEE);
        if (inscritsValides >= session.getCapaciteMax()) {
            throw new BadRequestException("La session est complète (capacité maximale atteinte).");
        }

        Inscription inscription = Inscription.builder()
            .participant(participant)
            .session(session)
            .dateInscription(LocalDateTime.now())
            .statut(StatutInscription.EN_ATTENTE)
            .notes(req.getNotes())
            .build();

        log.info("Inscription créée : participant={} session={}", participant.getId(), session.getId());
        return mapper.toResponse(inscriptionRepository.save(inscription));
    }

    @Override
    @Transactional
    public InscriptionResponse valider(Long id, Long adminId) {
        Inscription inscription = inscriptionRepository.findById(id)
            .orElseThrow(() -> new ResourceNotFoundException("Inscription", id));

        if (inscription.getStatut() != StatutInscription.EN_ATTENTE) {
            throw new BadRequestException(
                "Seules les inscriptions EN_ATTENTE peuvent être validées. Statut actuel : "
                + inscription.getStatut());
        }

        var admin = userRepository.findById(adminId)
            .orElseThrow(() -> new ResourceNotFoundException("User", adminId));

        inscription.setStatut(StatutInscription.VALIDEE);
        inscription.setValideeParUser(admin);
        inscription.setDateValidation(LocalDateTime.now());

        // Vérifier si la session est maintenant à pleine capacité → CONFIRMEE
        var session = inscription.getSession();
        long totalValides = inscriptionRepository.countBySessionIdAndStatut(
            session.getId(), StatutInscription.VALIDEE) + 1;
        if (totalValides >= session.getCapaciteMax()
                && session.getStatut() == StatutSession.A_VENIR) {
            session.setStatut(StatutSession.CONFIRMEE);
            sessionRepository.save(session);
            log.info("Session {} passée en CONFIRMEE (capacité atteinte)", session.getCode());
        }

        log.info("Inscription {} validée par admin {}", id, adminId);
        return mapper.toResponse(inscriptionRepository.save(inscription));
    }

    @Override
    @Transactional
    public InscriptionResponse annuler(Long id, String motif) {
        Inscription inscription = inscriptionRepository.findById(id)
            .orElseThrow(() -> new ResourceNotFoundException("Inscription", id));

        if (inscription.getStatut() == StatutInscription.ANNULEE) {
            throw new BadRequestException("Cette inscription est déjà annulée.");
        }

        inscription.setStatut(StatutInscription.ANNULEE);
        if (motif != null && !motif.isBlank()) {
            inscription.setNotes((inscription.getNotes() != null
                ? inscription.getNotes() + "\n" : "") + "Annulation : " + motif);
        }

        log.info("Inscription {} annulée", id);
        return mapper.toResponse(inscriptionRepository.save(inscription));
    }
}
