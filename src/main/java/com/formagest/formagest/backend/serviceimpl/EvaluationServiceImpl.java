package com.formagest.formagest.backend.serviceimpl;

import com.formagest.formagest.backend.dto.request.EvaluationRequest;
import com.formagest.formagest.backend.dto.response.EvaluationResponse;
import com.formagest.formagest.backend.exception.BadRequestException;
import com.formagest.formagest.backend.exception.ResourceNotFoundException;
import com.formagest.formagest.backend.model.Evaluation;
import com.formagest.formagest.backend.model.Inscription;
import com.formagest.formagest.backend.model.enums.ResultatEvaluation;
import com.formagest.formagest.backend.model.enums.StatutInscription;
import com.formagest.formagest.backend.repository.EvaluationRepository;
import com.formagest.formagest.backend.repository.InscriptionRepository;
import com.formagest.formagest.backend.repository.PresenceRepository;
import com.formagest.formagest.backend.repository.UserRepository;
import com.formagest.formagest.backend.service.EvaluationService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class EvaluationServiceImpl implements EvaluationService {

    private final EvaluationRepository  evaluationRepository;
    private final InscriptionRepository inscriptionRepository;
    private final PresenceRepository    presenceRepository;
    private final UserRepository        userRepository;

    @Override
    public List<EvaluationResponse> findBySession(Long sessionId) {
        return inscriptionRepository
            .findBySessionIdOrderByDateInscription(sessionId)
            .stream()
            .filter(i -> i.getStatut() == StatutInscription.VALIDEE)
            .map(i -> evaluationRepository.findByInscriptionId(i.getId())
                .map(this::toResponse)
                .orElseGet(() -> new EvaluationResponse(
                    i.getId(),
                    i.getParticipant().getUser().getFirstName() + " "
                        + i.getParticipant().getUser().getLastName(),
                    null,
                    ResultatEvaluation.NON_EVALUE,
                    null,
                    null
                )))
            .toList();
    }

    @Override
    @Transactional
    public EvaluationResponse noter(Long inscriptionId, EvaluationRequest req, Long formateurId) {
        Inscription inscription = inscriptionRepository.findById(inscriptionId)
            .orElseThrow(() -> new ResourceNotFoundException("Inscription", inscriptionId));

        // Règle : on ne peut évaluer que les participants présents
        presenceRepository.findByInscriptionId(inscriptionId).ifPresent(p -> {
            if (!p.isPresent()) {
                throw new BadRequestException("Impossible d'évaluer un participant absent.");
            }
        });

        Evaluation evaluation = evaluationRepository.findByInscriptionId(inscriptionId)
            .orElse(Evaluation.builder().inscription(inscription).build());

        evaluation.setNote(req.getNote());
        evaluation.setCommentaire(req.getCommentaire());
        evaluation.setDateEvaluation(LocalDateTime.now());

        if (formateurId != null) {
            userRepository.findById(formateurId).ifPresent(evaluation::setEvalueeParUser);
        }

        // Calcul automatique du résultat selon le seuil de réussite de la session
        int seuil = inscription.getSession().getSeuilReussite();
        if (req.getNote() != null) {
            evaluation.setResultat(
                req.getNote().compareTo(BigDecimal.valueOf(seuil)) >= 0
                    ? ResultatEvaluation.REUSSITE
                    : ResultatEvaluation.ECHEC
            );
        } else {
            evaluation.setResultat(ResultatEvaluation.NON_EVALUE);
        }

        return toResponse(evaluationRepository.save(evaluation));
    }

    private EvaluationResponse toResponse(Evaluation e) {
        return new EvaluationResponse(
            e.getInscription().getId(),
            e.getInscription().getParticipant().getUser().getFirstName() + " "
                + e.getInscription().getParticipant().getUser().getLastName(),
            e.getNote(),
            e.getResultat(),
            e.getCommentaire(),
            e.getDateEvaluation()
        );
    }
}
