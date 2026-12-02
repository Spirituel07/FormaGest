package com.formagest.dashboard;

import com.formagest.session.SessionDtos.Session;
import com.formagest.session.SessionService;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;

import java.time.LocalDate;
import java.time.Month;
import java.time.YearMonth;
import java.time.format.TextStyle;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.TreeSet;

@Service
public class DashboardService {

    public record Kpi(Long value, Long delta) {
    }

    public record Kpis(Kpi formationsEnCours, long inscrits, Kpi tauxRemplissage, Kpi tauxReussite) {
    }

    public record ChartMonth(int month, String label, long current, long previous) {
    }

    public record Chart(int year, int previousYear, List<ChartMonth> months) {
    }

    public record Todo(long inscriptionsAValider, long sessionsAPreparer, long attestationsAEnvoyer,
                       String attestationsSousTitre) {
    }

    public record Dashboard(int year, List<Integer> years, String moisCourant, String moisPrecedent,
                            Kpis kpis, Chart chart, Todo todo, List<Session> prochainesSessions) {
    }

    private final JdbcTemplate jdbc;
    private final SessionService sessions;

    public DashboardService(JdbcTemplate jdbc, SessionService sessions) {
        this.jdbc = jdbc;
        this.sessions = sessions;
    }

    public Dashboard build(Integer requestedYear) {
        LocalDate today = LocalDate.now();
        int year = requestedYear == null ? today.getYear() : requestedYear;
        YearMonth currentMonth = YearMonth.from(today);
        YearMonth previousMonth = currentMonth.minusMonths(1);

        // ── Indicateurs ───────────────────────────────────────────
        Long formationsNow = activeFormations(currentMonth);
        Long formationsPrev = activeFormations(previousMonth);
        Kpi formations = new Kpi(formationsNow, formationsNow - formationsPrev);

        Long inscrits = jdbc.queryForObject("""
                select count(distinct i.participant_id)
                  from inscriptions i join sessions s on s.id = i.session_id
                 where i.statut = 'VALIDEE' and extract(year from s.date_debut) = ?
                """, Long.class, year);

        Long fillYear = fillRate(LocalDate.of(year, 1, 1), LocalDate.of(year, 12, 31));
        Long fillMonthNow = fillRate(currentMonth.atDay(1), currentMonth.atEndOfMonth());
        Long fillMonthPrev = fillRate(previousMonth.atDay(1), previousMonth.atEndOfMonth());
        Kpi remplissage = new Kpi(fillYear, fillMonthNow == null || fillMonthPrev == null ? null : fillMonthNow - fillMonthPrev);

        Long successYear = successRate(year);
        Long successPrev = successRate(year - 1);
        Kpi reussite = new Kpi(successYear, successYear == null || successPrev == null ? null : successYear - successPrev);

        // ── Graphique : 6 mois, année choisie vs année précédente ─────
        int endMonth = year == today.getYear() ? today.getMonthValue() : 12;
        int startMonth = Math.max(1, Math.min(endMonth - 5, 7));
        Map<Integer, Long> current = monthlyValidated(year);
        Map<Integer, Long> previous = monthlyValidated(year - 1);
        List<ChartMonth> months = new ArrayList<>();
        for (int m = startMonth; m <= Math.min(startMonth + 5, 12); m++) {
            String label = Month.of(m).getDisplayName(TextStyle.SHORT, Locale.FRENCH);
            months.add(new ChartMonth(m, label, current.getOrDefault(m, 0L), previous.getOrDefault(m, 0L)));
        }

        // ── À suivre ──────────────────────────────────────────────
        Long aValider = jdbc.queryForObject("select count(*) from inscriptions where statut = 'EN_ATTENTE'", Long.class);
        Long aPreparer = jdbc.queryForObject("""
                select count(*) from sessions
                 where statut in ('A_VENIR', 'CONFIRMEE') and date_debut between current_date and current_date + 14
                """, Long.class);
        String attestationsFrom = """
                  from inscriptions i
                  join sessions s on s.id = i.session_id
                  join presences p on p.inscription_id = i.id and p.present = true
                  join evaluations ev on ev.inscription_id = i.id and ev.resultat = 'REUSSITE'
                  left join attestations a on a.inscription_id = i.id
                 where i.statut = 'VALIDEE' and s.statut = 'TERMINEE'
                   and s.date_fin >= current_date - 90
                   and (a.id is null or a.date_envoi is null)
                """;
        Long attestations = jdbc.queryForObject("select count(*)" + attestationsFrom, Long.class);
        String sousTitre = null;
        List<String> latest = jdbc.query("""
                select f.titre || '|' || s.date_fin
                  from sessions s
                  join formations f on f.id = s.formation_id
                 where s.statut = 'TERMINEE' and s.date_fin >= current_date - 90
                   and exists (
                       select 1
                         from inscriptions i
                         join presences p on p.inscription_id = i.id and p.present = true
                         join evaluations ev on ev.inscription_id = i.id and ev.resultat = 'REUSSITE'
                         left join attestations a on a.inscription_id = i.id
                        where i.session_id = s.id and i.statut = 'VALIDEE'
                          and (a.id is null or a.date_envoi is null))
                 order by s.date_fin desc limit 1
                """, (rs, n) -> rs.getString(1));
        if (!latest.isEmpty() && latest.get(0) != null) {
            sousTitre = formatSubtitle(latest.get(0));
        }

        return new Dashboard(year, years(today.getYear()),
                monthName(currentMonth), monthName(previousMonth),
                new Kpis(formations, inscrits == null ? 0 : inscrits, remplissage, reussite),
                new Chart(year, year - 1, months),
                new Todo(aValider == null ? 0 : aValider, aPreparer == null ? 0 : aPreparer,
                        attestations == null ? 0 : attestations, sousTitre),
                sessions.upcoming(5));
    }

    // ── requêtes ─────────────────────────────────────────────────

    private Long activeFormations(YearMonth ym) {
        return jdbc.queryForObject("""
                select count(distinct formation_id) from sessions
                 where statut <> 'ANNULEE' and date_debut <= ? and date_fin >= ?
                """, Long.class, ym.atEndOfMonth(), ym.atDay(1));
    }

    /** Taux de remplissage en %, ou null s'il n'y a aucune capacité sur la période. */
    private Long fillRate(LocalDate from, LocalDate to) {
        return jdbc.queryForObject("""
                select case when coalesce(sum(x.cap), 0) = 0 then null
                            else round(100.0 * sum(x.ins) / sum(x.cap)) end
                  from (select s.capacite_max as cap,
                               (select count(*) from inscriptions i where i.session_id = s.id and i.statut = 'VALIDEE') as ins
                          from sessions s
                         where s.statut <> 'ANNULEE' and s.date_debut between ? and ?) x
                """, Long.class, from, to);
    }

    /** Taux de réussite en % sur les évaluations notées, ou null s'il n'y en a aucune. */
    private Long successRate(int year) {
        return jdbc.queryForObject("""
                select case when count(*) filter (where ev.resultat in ('REUSSITE', 'ECHEC')) = 0 then null
                            else round(100.0 * count(*) filter (where ev.resultat = 'REUSSITE')
                                       / count(*) filter (where ev.resultat in ('REUSSITE', 'ECHEC'))) end
                  from evaluations ev
                  join inscriptions i on i.id = ev.inscription_id
                  join sessions s on s.id = i.session_id
                 where extract(year from s.date_debut) = ?
                """, Long.class, year);
    }

    private Map<Integer, Long> monthlyValidated(int year) {
        Map<Integer, Long> map = new HashMap<>();
        jdbc.query("""
                select extract(month from date_inscription)::int as m, count(*) as n
                  from inscriptions
                 where statut = 'VALIDEE' and extract(year from date_inscription) = ?
                 group by 1
                """, rs -> {
            map.put(rs.getInt("m"), rs.getLong("n"));
        }, year);
        return map;
    }

    private List<Integer> years(int currentYear) {
        TreeSet<Integer> set = new TreeSet<>();
        set.add(currentYear);
        jdbc.query("select distinct extract(year from date_debut)::int as y from sessions",
                rs -> {
                    set.add(rs.getInt("y"));
                });
        return new ArrayList<>(set.descendingSet());
    }

    private static String monthName(YearMonth ym) {
        return ym.getMonth().getDisplayName(TextStyle.FULL, Locale.FRENCH);
    }

    private static String formatSubtitle(String raw) {
        int sep = raw.lastIndexOf('|');
        String titre = raw.substring(0, sep);
        LocalDate end = LocalDate.parse(raw.substring(sep + 1));
        return titre + " · " + end.getMonth().getDisplayName(TextStyle.FULL, Locale.FRENCH);
    }
}
