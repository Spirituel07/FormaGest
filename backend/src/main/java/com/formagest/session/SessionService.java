package com.formagest.session;

import com.formagest.common.ApiException;
import com.formagest.common.Codes;
import com.formagest.common.Sql;
import com.formagest.session.SessionDtos.Request;
import com.formagest.session.SessionDtos.Session;
import com.formagest.session.SessionDtos.SessionPage;
import com.formagest.session.SessionDtos.Stats;
import com.formagest.session.SessionDtos.TabCounts;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.RowMapper;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.time.LocalTime;
import java.time.YearMonth;
import java.time.format.DateTimeParseException;
import java.util.List;

@Service
public class SessionService {

    private static final String SELECT = """
            select s.id, s.code, s.formation_id, f.titre as formation_titre, f.code as formation_code,
                   s.formateur_id, u.first_name, u.last_name,
                   s.date_debut, s.date_fin, s.heure_debut, s.heure_fin, s.lieu, s.salle,
                   s.capacite_max, s.statut, s.seuil_reussite,
                   (select count(*) from inscriptions i where i.session_id = s.id and i.statut = 'VALIDEE') as inscrits
              from sessions s
              join formations f on f.id = s.formation_id
              left join formateurs fo on fo.id = s.formateur_id
              left join users u on u.id = fo.user_id
            """;

    private static final RowMapper<Session> MAPPER = (rs, i) -> new Session(
            rs.getLong("id"), rs.getString("code"), rs.getLong("formation_id"),
            rs.getString("formation_titre"), rs.getString("formation_code"),
            Sql.longOrNull(rs, "formateur_id"),
            Sql.fullName(rs.getString("first_name"), rs.getString("last_name")),
            Sql.date(rs, "date_debut"), Sql.date(rs, "date_fin"),
            Sql.time(rs, "heure_debut"), Sql.time(rs, "heure_fin"),
            rs.getString("lieu"), rs.getString("salle"),
            rs.getInt("capacite_max"), rs.getInt("inscrits"), rs.getString("statut"), rs.getInt("seuil_reussite"));

    private final JdbcTemplate jdbc;

    public SessionService(JdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    public SessionPage search(String search, String mois, String lieu, String statut, String onglet,
                              int page, int size) {
        int safeSize = Math.min(Math.max(size, 1), 500);
        int safePage = Math.max(page, 0);

        // Condition commune : période (mois) — utilisée aussi pour les compteurs et statistiques.
        Sql.Where period = new Sql.Where();
        if (Sql.hasText(mois)) {
            YearMonth ym = parseMonth(mois);
            period.and("s.date_debut <= ? and s.date_fin >= ?", ym.atEndOfMonth(), ym.atDay(1));
        }

        Sql.Where where = new Sql.Where();
        if (Sql.hasText(mois)) {
            YearMonth ym = parseMonth(mois);
            where.and("s.date_debut <= ? and s.date_fin >= ?", ym.atEndOfMonth(), ym.atDay(1));
        }
        String like = Sql.likePattern(search);
        if (like != null) {
            where.and("(lower(f.titre) like ? or lower(s.code) like ?)", like, like);
        }
        if (Sql.hasText(lieu)) {
            where.and("s.lieu = ?", lieu);
        }
        if (Sql.hasText(statut)) {
            where.and("s.statut = ?", statut);
        }
        if ("en-cours".equals(onglet)) {
            where.and("s.statut = 'EN_COURS'");
        } else if ("a-venir".equals(onglet)) {
            where.and("s.statut in ('A_VENIR', 'CONFIRMEE')");
        } else if ("terminees".equals(onglet)) {
            where.and("s.statut = 'TERMINEE'");
        }

        Long total = jdbc.queryForObject(
                "select count(*) from sessions s join formations f on f.id = s.formation_id" + where.sql(),
                Long.class, where.args());
        List<Session> items = jdbc.query(
                SELECT + where.sql() + " order by s.date_debut, s.id limit ? offset ?",
                MAPPER, where.argsWith(safeSize, safePage * safeSize));

        String periodFrom = " from sessions s join formations f on f.id = s.formation_id" + period.sql();
        Stats stats = jdbc.queryForObject("""
                select count(*) as n,
                       coalesce(sum(x.ins), 0) as ins,
                       coalesce(sum(case when x.statut in ('ANNULEE', 'TERMINEE') then 0
                                         else greatest(x.cap - x.ins, 0) end), 0) as places
                  from (select s.statut, s.capacite_max as cap,
                               (select count(*) from inscriptions i where i.session_id = s.id and i.statut = 'VALIDEE') as ins
                """ + periodFrom + ") x",
                (rs, i) -> new Stats(rs.getLong("n"), rs.getLong("ins"), rs.getLong("places")), period.args());

        TabCounts tabs = jdbc.queryForObject("""
                select count(*),
                       count(*) filter (where s.statut = 'EN_COURS'),
                       count(*) filter (where s.statut in ('A_VENIR', 'CONFIRMEE')),
                       count(*) filter (where s.statut = 'TERMINEE')
                """ + periodFrom,
                (rs, i) -> new TabCounts(rs.getLong(1), rs.getLong(2), rs.getLong(3), rs.getLong(4)), period.args());

        return new SessionPage(items, total == null ? 0 : total, safePage, safeSize, stats, tabs);
    }

    public Session get(long id) {
        List<Session> found = jdbc.query(SELECT + " where s.id = ?", MAPPER, id);
        if (found.isEmpty()) {
            throw ApiException.notFound("Session introuvable");
        }
        return found.get(0);
    }

    /** Prochaines sessions (non terminées, non annulées), pour le tableau de bord. */
    public List<Session> upcoming(int limit) {
        return jdbc.query(SELECT + """
                 where s.date_fin >= current_date and s.statut in ('A_VENIR', 'EN_COURS', 'CONFIRMEE')
                 order by s.date_debut, s.id limit ?
                """, MAPPER, limit);
    }

    public List<String> lieux() {
        return jdbc.queryForList(
                "select distinct lieu from sessions where lieu is not null and lieu <> '' order by lieu", String.class);
    }

    @Transactional
    public Session create(Request r) {
        Validated v = validate(r, null);
        String formationCode = jdbc.queryForObject("select code from formations where id = ?", String.class, r.formationId());
        String code = Codes.sessionCode(formationCode, r.dateDebut(), this::codeExists);
        Long id = jdbc.queryForObject("""
                insert into sessions (code, formation_id, formateur_id, date_debut, date_fin, heure_debut, heure_fin,
                                      lieu, salle, capacite_max, statut, seuil_reussite)
                values (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?) returning id
                """, Long.class,
                code, r.formationId(), r.formateurId(), r.dateDebut(), r.dateFin(), v.heureDebut, v.heureFin,
                blankToNull(r.lieu()), blankToNull(r.salle()), r.capaciteMax(), v.statut, v.seuil);
        return get(id);
    }

    @Transactional
    public Session update(long id, Request r) {
        get(id);
        Validated v = validate(r, id);
        Long inscrits = jdbc.queryForObject(
                "select count(*) from inscriptions where session_id = ? and statut = 'VALIDEE'", Long.class, id);
        if (inscrits != null && r.capaciteMax() < inscrits) {
            throw ApiException.badRequest("La capacité ne peut pas être inférieure au nombre d'inscrits (" + inscrits + ")");
        }
        jdbc.update("""
                update sessions
                   set formation_id = ?, formateur_id = ?, date_debut = ?, date_fin = ?, heure_debut = ?, heure_fin = ?,
                       lieu = ?, salle = ?, capacite_max = ?, statut = ?, seuil_reussite = ?, updated_at = now()
                 where id = ?
                """,
                r.formationId(), r.formateurId(), r.dateDebut(), r.dateFin(), v.heureDebut, v.heureFin,
                blankToNull(r.lieu()), blankToNull(r.salle()), r.capaciteMax(), v.statut, v.seuil, id);
        return get(id);
    }

    public Session updateStatut(long id, String statut) {
        int rows = jdbc.update("update sessions set statut = ?, updated_at = now() where id = ?", statut, id);
        if (rows == 0) {
            throw ApiException.notFound("Session introuvable");
        }
        return get(id);
    }

    public void delete(long id) {
        Long inscriptions = jdbc.queryForObject("select count(*) from inscriptions where session_id = ?", Long.class, id);
        if (inscriptions != null && inscriptions > 0) {
            throw ApiException.conflict("Cette session a des inscriptions : annulez-la plutôt que de la supprimer.");
        }
        int rows = jdbc.update("delete from sessions where id = ?", id);
        if (rows == 0) {
            throw ApiException.notFound("Session introuvable");
        }
    }

    // ── validation ──────────────────────────────────────────────

    private record Validated(LocalTime heureDebut, LocalTime heureFin, String statut, int seuil) {
    }

    private Validated validate(Request r, Long sessionId) {
        if (r.dateFin().isBefore(r.dateDebut())) {
            throw ApiException.badRequest("La date de fin doit être postérieure ou égale à la date de début");
        }
        LocalTime start = r.heureDebut() == null ? LocalTime.of(9, 0) : r.heureDebut();
        LocalTime end = r.heureFin() == null ? LocalTime.of(17, 0) : r.heureFin();
        if (!end.isAfter(start)) {
            throw ApiException.badRequest("L'heure de fin doit être postérieure à l'heure de début");
        }
        Long formations = jdbc.queryForObject("select count(*) from formations where id = ?", Long.class, r.formationId());
        if (formations == null || formations == 0) {
            throw ApiException.badRequest("Formation introuvable");
        }
        String statut = r.statut() == null ? "A_VENIR" : r.statut();
        if (r.formateurId() != null) {
            Long formateurs = jdbc.queryForObject("select count(*) from formateurs where id = ?", Long.class, r.formateurId());
            if (formateurs == null || formateurs == 0) {
                throw ApiException.badRequest("Formateur introuvable");
            }
            if (!"ANNULEE".equals(statut) && !"TERMINEE".equals(statut)) {
                Long overlaps = jdbc.queryForObject("""
                        select count(*) from sessions
                         where formateur_id = ? and statut not in ('ANNULEE', 'TERMINEE')
                           and date_debut <= ? and date_fin >= ? and id <> ?
                        """, Long.class, r.formateurId(), r.dateFin(), r.dateDebut(), sessionId == null ? -1L : sessionId);
                if (overlaps != null && overlaps > 0) {
                    throw ApiException.conflict("Ce formateur anime déjà une session sur cette période");
                }
            }
        }
        return new Validated(start, end, statut, r.seuilReussite() == null ? 10 : r.seuilReussite());
    }

    private boolean codeExists(String code) {
        Long n = jdbc.queryForObject("select count(*) from sessions where code = ?", Long.class, code);
        return n != null && n > 0;
    }

    private static YearMonth parseMonth(String mois) {
        try {
            return YearMonth.parse(mois);
        } catch (DateTimeParseException ex) {
            throw ApiException.badRequest("Mois invalide (format attendu : AAAA-MM)");
        }
    }

    private static String blankToNull(String s) {
        return s == null || s.isBlank() ? null : s.trim();
    }
}
