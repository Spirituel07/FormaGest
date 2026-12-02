package com.formagest.formagest.backend.serviceimpl;

import com.formagest.formagest.backend.dto.request.PresenceRequest;
import com.formagest.formagest.backend.dto.response.PresenceResponse;
import com.formagest.formagest.backend.exception.BadRequestException;
import com.formagest.formagest.backend.exception.ResourceNotFoundException;
import com.formagest.formagest.backend.model.Inscription;
import com.formagest.formagest.backend.model.Presence;
import com.formagest.formagest.backend.repository.InscriptionRepository;
import com.formagest.formagest.backend.repository.PresenceRepository;
import com.formagest.formagest.backend.repository.UserRepository;
import com.formagest.formagest.backend.service.PresenceService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class PresenceServiceImpl implements PresenceService {

    private final PresenceRepository  presenceRepository;
    private final InscriptionRepository inscriptionRepository;
    private final UserRepository      userRepository;

    @Override
    public List<PresenceResponse> findBySession(Long sessionId) {
        // On charge toutes les inscriptions VALIDEES de la session
        // et on y associe la présence si elle existe
        return inscriptionRepository
            .findBySessionIdOrderByDateInscription(sessionId)
            .stream()
            .filter(i -> i.getStatut().name().equals("VALIDEE"))
            .map(i -> {
                var pOpt = presenceRepository.findByInscriptionId(i.getId());
                boolean present = pOpt.map(Presence::isPresent).orElse(false);
                String just    = pOpt.map(Presence::getJustification).orElse(null);
                LocalDateTime dt = pOpt.map(Presence::getDateSaisie).orElse(null);

                return new PresenceResponse(
                    i.getId(),
                    i.getParticipant().getUser().getFirstName() + " " + i.getParticipant().getUser().getLastName(),
                    i.getParticipant().getUser().getEmail(),
                    i.getParticipant().getEntreprise() != null ? i.getParticipant().getEntreprise().getNom() : null,
                    present, just, dt
                );
            })
            .toList();
    }

    @Override
    @Transactional
    public PresenceResponse enregistrer(Long inscriptionId, PresenceRequest req, Long formateurId) {
        Inscription inscription = inscriptionRepository.findById(inscriptionId)
            .orElseThrow(() -> new ResourceNotFoundException("Inscription", inscriptionId));

        var formateur = formateurId != null
            ? userRepository.findById(formateurId).orElse(null)
            : null;

        Presence presence = presenceRepository.findByInscriptionId(inscriptionId)
            .orElse(Presence.builder().inscription(inscription).build());

        presence.setPresent(req.getPresent());
        presence.setJustification(req.getJustification());
        presence.setDateSaisie(LocalDateTime.now());
        presence.setSaisiePar(formateur);

        presenceRepository.save(presence);

        return new PresenceResponse(
            inscriptionId,
            inscription.getParticipant().getUser().getFirstName() + " " + inscription.getParticipant().getUser().getLastName(),
            inscription.getParticipant().getUser().getEmail(),
            inscription.getParticipant().getEntreprise() != null ? inscription.getParticipant().getEntreprise().getNom() : null,
            presence.isPresent(),
            presence.getJustification(),
            presence.getDateSaisie()
        );
    }

    @Override
    @Transactional
    public void enregistrerBatch(Long sessionId, Map<Long, Boolean> presences, Long formateurId) {
        presences.forEach((inscriptionId, present) -> {
            var req = new PresenceRequest(present, null);
            enregistrer(inscriptionId, req, formateurId);
        });
    }
}