package com.formagest.formagest.backend.serviceimpl;

import com.formagest.formagest.backend.dto.request.CreateInscriptionRequest;
import com.formagest.formagest.backend.dto.response.ApprenantDashboardResponse;
import com.formagest.formagest.backend.dto.response.MonInscriptionResponse;
import com.formagest.formagest.backend.dto.response.SessionOuverteResponse;
import com.formagest.formagest.backend.exception.ResourceNotFoundException;
import com.formagest.formagest.backend.model.Inscription;
import com.formagest.formagest.backend.model.Participant;
import com.formagest.formagest.backend.model.User;
import com.formagest.formagest.backend.model.enums.ResultatEvaluation;
import com.formagest.formagest.backend.model.enums.StatutFormation;
import com.formagest.formagest.backend.model.enums.StatutInscription;
import com.formagest.formagest.backend.model.enums.StatutParticipant;
import com.formagest.formagest.backend.model.enums.StatutSession;
import com.formagest.formagest.backend.repository.ApprenantQueryRepository;
import com.formagest.formagest.backend.repository.InscriptionRepository;
import com.formagest.formagest.backend.repository.ParticipantRepository;
import com.formagest.formagest.backend.repository.UserRepository;
import com.formagest.formagest.backend.service.ApprenantService;
import com.formagest.formagest.backend.service.InscriptionService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

@Service
@RequiredArgsConstructor
@Transactional
public class ApprenantServiceImpl implements ApprenantService {

    private static final List<StatutSession> OUVERTES = List.of(StatutSession.A_VENIR, StatutSession.CONFIRMEE);

    private final ApprenantQueryRepository queries;
    private final UserRepository           userRepository;
    private final ParticipantRepository    participantRepository;
    private final InscriptionRepository    inscriptionRepository;
    private final InscriptionService       inscriptionService;

    @Override
    public ApprenantDashboardResponse dashboard(String email) {
        Participant participant = participant(email);
        List<MonInscriptionResponse> toutes = mesInscriptions(participant);
        LocalDate today = LocalDate.now();

        long validees  = toutes.stream().filter(i -> i.statut() == StatutInscription.VALIDEE).count();
        long enAttente = toutes.stream().filter(i -> i.statut() == StatutInscription.EN_ATTENTE).count();
        long terminees = toutes.stream().filter(i -> i.statut() == StatutInscription.VALIDEE
                && i.sessionStatut() == StatutSession.TERMINEE).count();
        long reussites = toutes.stream().filter(i -> i.resultat() == ResultatEvaluation.REUSSITE).count();

        List<MonInscriptionResponse> prochaines = toutes.stream()
                .filter(i -> i.statut() != StatutInscription.ANNULEE && !i.dateFin().isBefore(today))
                .sorted((a, b) -> a.dateDebut().compareTo(b.dateDebut()))
                .limit(5)
                .toList();

        return new ApprenantDashboardResponse(participant.getUser().getFirstName(),
                validees, enAttente, terminees, reussites, prochaines);
    }

    @Override
    public List<MonInscriptionResponse> mesInscriptions(String email) {
        return mesInscriptions(participant(email));
    }

    @Override
    public List<SessionOuverteResponse> catalogue(String email) {
        Participant participant = participant(email);
        Map<Long, StatutInscription> mesStatuts = new HashMap<>();
        for (Inscription i : queries.findMesInscriptions(participant.getId())) {
            mesStatuts.put(i.getSession().getId(), i.getStatut());
        }
        return queries.findSessionsOuvertes(LocalDate.now(), OUVERTES, StatutFormation.PUBLIEE).stream()
                .map(s -> {
                    long valides = inscriptionRepository.countBySessionIdAndStatut(s.getId(), StatutInscription.VALIDEE);
                    return new SessionOuverteResponse(
                            s.getId(), s.getCode(), s.getFormation().getTitre(),
                            s.getFormation().getCategorie() == null ? null : s.getFormation().getCategorie().getNom(),
                            s.getFormation().getDureeHeures(), s.getFormation().getPrixHt(),
                            s.getFormation().getFormat(), s.getDateDebut(), s.getDateFin(), s.getLieu(),
                            (int) Math.max(s.getCapaciteMax() - valides, 0L), mesStatuts.get(s.getId()));
                })
                .toList();
    }

    @Override
    public void sinscrire(String email, Long sessionId, String notes) {
        Participant participant = participant(email);
        // Réutilise les règles du module Inscriptions : doublon, session ouverte, capacité.
        inscriptionService.create(new CreateInscriptionRequest(participant.getId(), sessionId,
                notes == null || notes.isBlank() ? null : notes.trim()));
    }

    @Override
    public void annuler(String email, Long inscriptionId, String motif) {
        Participant participant = participant(email);
        // Un apprenant ne peut annuler que ses propres inscriptions.
        boolean mienne = queries.findMesInscriptions(participant.getId()).stream()
                .anyMatch(i -> i.getId().equals(inscriptionId));
        if (!mienne) {
            throw new ResourceNotFoundException("Inscription", inscriptionId);
        }
        inscriptionService.annuler(inscriptionId,
                motif == null || motif.isBlank() ? "Annulée par l'apprenant" : motif.trim());
    }

    // ── internes ─────────────────────────────────────────────
    /** Profil participant du compte connecté ; créé automatiquement s'il n'existe pas encore. */
    private Participant participant(String email) {
        return queries.findParticipantByEmail(email).orElseGet(() -> {
            User user = userRepository.findByEmail(email)
                    .orElseThrow(() -> new ResourceNotFoundException("Utilisateur", 0L));
            return participantRepository.save(Participant.builder()
                    .user(user).statut(StatutParticipant.ACTIF).build());
        });
    }

    private List<MonInscriptionResponse> mesInscriptions(Participant participant) {
        return queries.findMesInscriptions(participant.getId()).stream().map(i -> {
            var s = i.getSession();
            var ev = i.getEvaluation();
            boolean annulable = i.getStatut() != StatutInscription.ANNULEE
                    && (s.getStatut() == StatutSession.A_VENIR || s.getStatut() == StatutSession.CONFIRMEE);
            return new MonInscriptionResponse(i.getId(), s.getId(), s.getCode(), s.getFormation().getTitre(),
                    s.getDateDebut(), s.getDateFin(), s.getLieu(), s.getStatut(), i.getStatut(),
                    ev == null ? null : ev.getResultat(), ev == null ? null : ev.getNote(), annulable);
        }).toList();
    }
}
