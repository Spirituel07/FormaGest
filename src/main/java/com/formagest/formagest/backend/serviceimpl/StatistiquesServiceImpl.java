package com.formagest.formagest.backend.serviceimpl;

import com.formagest.formagest.backend.dto.response.*;
import com.formagest.formagest.backend.model.enums.ResultatEvaluation;
import com.formagest.formagest.backend.model.enums.StatutFormation;
import com.formagest.formagest.backend.model.enums.StatutInscription;
import com.formagest.formagest.backend.model.enums.StatutSession;
import com.formagest.formagest.backend.repository.*;
import com.formagest.formagest.backend.service.StatistiquesService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.time.format.TextStyle;
import java.util.*;
import java.util.stream.IntStream;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class StatistiquesServiceImpl implements StatistiquesService {

    private final FormationRepository    formationRepository;
    private final SessionRepository      sessionRepository;
    private final ParticipantRepository  participantRepository;
    private final InscriptionRepository  inscriptionRepository;
    private final EvaluationRepository   evaluationRepository;

    // ── Dashboard KPIs ──────────────────────────────────────────

    @Override
    public DashboardStatsResponse getDashboardStats() {
        long nbFormations   = formationRepository.count();
        long nbSessions     = sessionRepository.count();
        long nbParticipants = participantRepository.count();
        long nbInscrits     = inscriptionRepository.countByStatut(StatutInscription.VALIDEE);
        long nbEnAttente    = inscriptionRepository.countByStatut(StatutInscription.EN_ATTENTE);

        double tauxRemplissage = calculerTauxRemplissageMoyen();
        double tauxReussite    = calculerTauxReussiteMoyen();

        return new DashboardStatsResponse(
            nbFormations, nbSessions, nbParticipants,
            nbInscrits, nbEnAttente, 0,
            tauxRemplissage, tauxReussite
        );
    }

    // ── Statistiques complètes ───────────────────────────────────

    @Override
    public StatistiquesResponse getStatistiques(Integer annee) {
        int year = annee != null ? annee : LocalDate.now().getYear();

        long totalFormations   = formationRepository.count();
        long totalSessions     = sessionRepository.count();
        long totalParticipants = participantRepository.count();
        long totalInscrits     = inscriptionRepository.countByStatut(StatutInscription.VALIDEE);
        double tauxRemplissage = calculerTauxRemplissageMoyen();
        double tauxReussite    = calculerTauxReussiteMoyen();
        double noteMoyenne     = evaluationRepository.findGlobalAverageNote().orElse(0.0);

        List<MonthlyStatsResponse> parMois = buildMonthlyStats(year);
        List<FormationStatsResponse> topFormations = buildTopFormations();

        return new StatistiquesResponse(
            totalFormations, totalSessions, totalParticipants, totalInscrits,
            tauxRemplissage, tauxReussite, noteMoyenne,
            parMois, topFormations
        );
    }

    // ── Helpers privés ───────────────────────────────────────────

    private double calculerTauxRemplissageMoyen() {
        List<Object[]> sessions = sessionRepository.findAllSessionsWithCapacity();
        if (sessions.isEmpty()) return 0.0;

        double somme = sessions.stream().mapToDouble(row -> {
            long inscrits  = (Long) row[0];
            int  capacite  = (Integer) row[1];
            return capacite > 0 ? (inscrits * 100.0 / capacite) : 0;
        }).sum();

        return Math.round(somme / sessions.size() * 10) / 10.0;
    }

    private double calculerTauxReussiteMoyen() {
        long reussites = evaluationRepository
            .countByInscriptionSessionIdAndResultat(null, ResultatEvaluation.REUSSITE);
        // On utilise une requête globale — voir EvaluationRepository
        long evalues = evaluationRepository.findAll().stream()
            .filter(e -> e.getResultat() != ResultatEvaluation.NON_EVALUE)
            .count();
        if (evalues == 0) return 0.0;
        long totalReussites = evaluationRepository.findAll().stream()
            .filter(e -> e.getResultat() == ResultatEvaluation.REUSSITE)
            .count();
        return Math.round(totalReussites * 100.0 / evalues * 10) / 10.0;
    }

    private List<MonthlyStatsResponse> buildMonthlyStats(int annee) {
        // Récupérer les données depuis la BD
        List<Object[]> raw = inscriptionRepository.countValideesByMonth(annee);
        Map<Integer, Long> byMonth = new HashMap<>();
        raw.forEach(row -> byMonth.put(((Number) row[0]).intValue(), ((Number) row[1]).longValue()));

        // Construire une liste avec tous les mois (même ceux à 0)
        return IntStream.rangeClosed(1, 12).mapToObj(mois -> {
            String label = java.time.Month.of(mois)
                .getDisplayName(TextStyle.SHORT, Locale.FRENCH);
            return new MonthlyStatsResponse(
                mois, annee,
                label.substring(0,1).toUpperCase() + label.substring(1),
                byMonth.getOrDefault(mois, 0L)
            );
        }).toList();
    }

    private List<FormationStatsResponse> buildTopFormations() {
        return formationRepository.findAll().stream()
            .map(f -> {
                long nbSessions = sessionRepository.findByFormationId(f.getId(),
                    org.springframework.data.domain.Pageable.unpaged()).getTotalElements();
                long nbInscrits = sessionRepository.findByFormationId(f.getId(),
                    org.springframework.data.domain.Pageable.unpaged())
                    .stream()
                    .mapToLong(s -> inscriptionRepository.countBySessionIdAndStatut(
                        s.getId(), StatutInscription.VALIDEE))
                    .sum();
                long capaciteTotale = sessionRepository.findByFormationId(f.getId(),
                    org.springframework.data.domain.Pageable.unpaged())
                    .stream().mapToLong(s -> s.getCapaciteMax()).sum();

                double tRemplissage = capaciteTotale > 0
                    ? Math.round(nbInscrits * 100.0 / capaciteTotale * 10) / 10.0 : 0;

                return new FormationStatsResponse(
                    f.getId(), f.getTitre(), f.getCode(),
                    nbSessions, nbInscrits, tRemplissage, 0
                );
            })
            .sorted(Comparator.comparingLong(FormationStatsResponse::nbInscrits).reversed())
            .limit(10)
            .toList();
    }
}