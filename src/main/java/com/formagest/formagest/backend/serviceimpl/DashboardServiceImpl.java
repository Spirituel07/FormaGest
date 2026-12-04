package com.formagest.formagest.backend.serviceimpl;

import com.formagest.formagest.backend.dto.response.DashboardResponse;
import com.formagest.formagest.backend.dto.response.DashboardResponse.*;
import com.formagest.formagest.backend.model.Session;
import com.formagest.formagest.backend.model.enums.ResultatEvaluation;
import com.formagest.formagest.backend.model.enums.StatutInscription;
import com.formagest.formagest.backend.model.enums.StatutSession;
import com.formagest.formagest.backend.repository.GestionQueryRepository;
import com.formagest.formagest.backend.repository.InscriptionRepository;
import com.formagest.formagest.backend.service.DashboardService;
import com.formagest.formagest.backend.service.SessionService;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.time.Month;
import java.time.YearMonth;
import java.time.format.TextStyle;
import java.util.*;

/**
 * Tableau de bord.
 * Définitions retenues :
 *  - Formations en cours : formations ayant au moins une session non annulée sur le mois
 *  - Taux de remplissage : inscriptions validées / capacité des sessions non annulées
 *  - Taux de réussite    : évaluations « réussite » / évaluations notées (réussite + échec)
 */
@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class DashboardServiceImpl implements DashboardService {

    private static final int JOURS_ATTESTATIONS = 90;

    private final GestionQueryRepository queries;
    private final InscriptionRepository  inscriptionRepository;
    private final SessionService         sessionService;

    @Override
    public DashboardResponse build(Integer requestedYear) {
        LocalDate today = LocalDate.now();
        int year = requestedYear == null ? today.getYear() : requestedYear;
        YearMonth currentMonth  = YearMonth.from(today);
        YearMonth previousMonth = currentMonth.minusMonths(1);

        // ── Indicateurs ──────────────────────────────────────
        long formationsNow  = activeFormations(currentMonth);
        long formationsPrev = activeFormations(previousMonth);
        Kpi formations = new Kpi(formationsNow, formationsNow - formationsPrev);

        long inscrits = queries.countDistinctParticipantsInscrits(
                LocalDate.of(year, 1, 1), LocalDate.of(year, 12, 31), StatutInscription.VALIDEE);

        Long fillYear      = fillRate(LocalDate.of(year, 1, 1), LocalDate.of(year, 12, 31));
        Long fillMonthNow  = fillRate(currentMonth.atDay(1),  currentMonth.atEndOfMonth());
        Long fillMonthPrev = fillRate(previousMonth.atDay(1), previousMonth.atEndOfMonth());
        Kpi remplissage = new Kpi(fillYear, delta(fillMonthNow, fillMonthPrev));

        Long successYear = successRate(year);
        Long successPrev = successRate(year - 1);
        Kpi reussite = new Kpi(successYear, delta(successYear, successPrev));

        // ── Graphique : 6 mois, année choisie vs année précédente ──
        int endMonth   = year == today.getYear() ? today.getMonthValue() : 12;
        int startMonth = Math.max(1, Math.min(endMonth - 5, 7));
        Map<Integer, Long> current  = monthlyValidated(year);
        Map<Integer, Long> previous = monthlyValidated(year - 1);

        long max = 0;
        for (int m = startMonth; m <= Math.min(startMonth + 5, 12); m++) {
            max = Math.max(max, Math.max(current.getOrDefault(m, 0L), previous.getOrDefault(m, 0L)));
        }
        List<ChartMonth> months = new ArrayList<>();
        for (int m = startMonth; m <= Math.min(startMonth + 5, 12); m++) {
            long c = current.getOrDefault(m, 0L);
            long p = previous.getOrDefault(m, 0L);
            months.add(new ChartMonth(m, Month.of(m).getDisplayName(TextStyle.SHORT, Locale.FRENCH),
                    c, p, pct(c, max), pct(p, max)));
        }

        // ── À suivre ─────────────────────────────────────────
        long aValider  = inscriptionRepository.countByStatut(StatutInscription.EN_ATTENTE);
        long aPreparer = queries.countSessionsStartingBetween(today, today.plusDays(14),
                List.of(StatutSession.A_VENIR, StatutSession.CONFIRMEE));
        LocalDate depuis = today.minusDays(JOURS_ATTESTATIONS);
        long attestations = queries.countAttestationsAEnvoyer(depuis,
                StatutInscription.VALIDEE, StatutSession.TERMINEE, ResultatEvaluation.REUSSITE);
        String sousTitre = null;
        List<Session> latest = queries.findLatestSessionWithPendingAttestations(depuis,
                StatutInscription.VALIDEE, StatutSession.TERMINEE, ResultatEvaluation.REUSSITE,
                PageRequest.of(0, 1));
        if (!latest.isEmpty()) {
            Session s = latest.get(0);
            sousTitre = s.getFormation().getTitre() + " · "
                    + s.getDateFin().getMonth().getDisplayName(TextStyle.FULL, Locale.FRENCH);
        }

        return new DashboardResponse(year, years(today.getYear()),
                monthName(currentMonth), monthName(previousMonth),
                new Kpis(formations, inscrits, remplissage, reussite),
                new Chart(year, year - 1, months),
                new Todo(aValider, aPreparer, attestations, sousTitre),
                sessionService.upcoming(5));
    }

    // ── requêtes ─────────────────────────────────────────────
    private long activeFormations(YearMonth ym) {
        return queries.countActiveFormations(ym.atDay(1), ym.atEndOfMonth(), StatutSession.ANNULEE);
    }

    /** Taux de remplissage en %, ou null s'il n'y a aucune capacité sur la période. */
    private Long fillRate(LocalDate from, LocalDate to) {
        long capacite = queries.sumCapacite(from, to, StatutSession.ANNULEE);
        if (capacite == 0) {
            return null;
        }
        long inscrits = queries.countValidatedInscriptions(from, to,
                StatutInscription.VALIDEE, StatutSession.ANNULEE);
        return Math.round(100.0 * inscrits / capacite);
    }

    /** Taux de réussite en % sur les évaluations notées, ou null s'il n'y en a aucune. */
    private Long successRate(int year) {
        LocalDate from = LocalDate.of(year, 1, 1);
        LocalDate to   = LocalDate.of(year, 12, 31);
        long reussites = queries.countEvaluations(from, to, ResultatEvaluation.REUSSITE);
        long echecs    = queries.countEvaluations(from, to, ResultatEvaluation.ECHEC);
        long total = reussites + echecs;
        return total == 0 ? null : Math.round(100.0 * reussites / total);
    }

    private Map<Integer, Long> monthlyValidated(int year) {
        Map<Integer, Long> map = new HashMap<>();
        for (Object[] row : inscriptionRepository.countValideesByMonth(year)) {
            map.put(((Number) row[0]).intValue(), ((Number) row[1]).longValue());
        }
        return map;
    }

    private List<Integer> years(int currentYear) {
        TreeSet<Integer> set = new TreeSet<>(queries.findSessionYears());
        set.add(currentYear);
        return new ArrayList<>(set.descendingSet());
    }

    private static Long delta(Long now, Long before) {
        return now == null || before == null ? null : now - before;
    }

    private static int pct(long value, long max) {
        return max == 0 ? 0 : (int) Math.round(100.0 * value / max);
    }

    private static String monthName(YearMonth ym) {
        return ym.getMonth().getDisplayName(TextStyle.FULL, Locale.FRENCH);
    }
}
