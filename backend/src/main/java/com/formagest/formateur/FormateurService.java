package com.formagest.formateur;

import com.formagest.common.ApiException;
import com.formagest.common.Sql;
import com.formagest.formateur.FormateurDtos.Formateur;
import com.formagest.formateur.FormateurDtos.FormateurDetail;
import com.formagest.formateur.FormateurDtos.FormateurList;
import com.formagest.formateur.FormateurDtos.NextSession;
import com.formagest.formateur.FormateurDtos.Request;
import com.formagest.formateur.FormateurDtos.SessionLine;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

@Service
public class FormateurService {

    private static final String SELECT = """
            select fo.id, fo.user_id, u.first_name, u.last_name, u.email, fo.specialite, fo.telephone, fo.disponibilite,
                   (select count(*) from formations f where f.formateur_id = fo.id) as nb_formations
              from formateurs fo
              join users u on u.id = fo.user_id
            """;

    private final JdbcTemplate jdbc;
    private final PasswordEncoder encoder;

    public FormateurService(JdbcTemplate jdbc, PasswordEncoder encoder) {
        this.jdbc = jdbc;
        this.encoder = encoder;
    }

    public FormateurList list(String search, String specialite, String disponibilite) {
        Sql.Where where = new Sql.Where();
        String like = Sql.likePattern(search);
        if (like != null) {
            where.and("(lower(u.first_name || ' ' || u.last_name) like ? or lower(u.email) like ? "
                    + "or lower(coalesce(fo.specialite, '')) like ?)", like, like, like);
        }
        if (Sql.hasText(specialite)) {
            where.and("fo.specialite = ?", specialite);
        }
        if (Sql.hasText(disponibilite)) {
            where.and("fo.disponibilite = ?", disponibilite);
        }

        Map<Long, NextSession> next = nextSessions();
        List<Formateur> items = jdbc.query(SELECT + where.sql() + " order by u.last_name, u.first_name, fo.id",
                (rs, i) -> {
                    long id = rs.getLong("id");
                    return new Formateur(id, rs.getLong("user_id"), rs.getString("first_name"),
                            rs.getString("last_name"), rs.getString("email"), rs.getString("specialite"),
                            rs.getString("telephone"), rs.getString("disponibilite"),
                            rs.getLong("nb_formations"), next.get(id));
                }, where.args());
        return new FormateurList(items, items.size());
    }

    public List<String> specialites() {
        return jdbc.queryForList(
                "select distinct specialite from formateurs where specialite is not null and specialite <> '' order by specialite",
                String.class);
    }

    public FormateurDetail detail(long id) {
        Formateur formateur = find(id);
        List<SessionLine> sessions = jdbc.query("""
                select s.id, s.code, f.titre, s.date_debut, s.date_fin, s.lieu, s.statut
                  from sessions s join formations f on f.id = s.formation_id
                 where s.formateur_id = ?
                 order by s.date_debut desc limit 20
                """, (rs, i) -> new SessionLine(rs.getLong("id"), rs.getString("code"), rs.getString("titre"),
                Sql.date(rs, "date_debut"), Sql.date(rs, "date_fin"), rs.getString("lieu"), rs.getString("statut")), id);
        return new FormateurDetail(formateur, sessions);
    }

    @Transactional
    public Formateur create(Request r) {
        if (!Sql.hasText(r.password())) {
            throw ApiException.badRequest("Le mot de passe provisoire est obligatoire");
        }
        ensureEmailAvailable(r.email(), null);
        Long userId = jdbc.queryForObject("""
                insert into users (first_name, last_name, email, password, role)
                values (?, ?, ?, ?, 'FORMATEUR') returning id
                """, Long.class, r.firstName().trim(), r.lastName().trim(), r.email().trim().toLowerCase(),
                encoder.encode(r.password()));
        Long id = jdbc.queryForObject("""
                insert into formateurs (user_id, specialite, telephone, disponibilite)
                values (?, ?, ?, ?) returning id
                """, Long.class, userId, blankToNull(r.specialite()), blankToNull(r.telephone()),
                r.disponibilite() == null ? "DISPONIBLE" : r.disponibilite());
        return find(id);
    }

    @Transactional
    public Formateur update(long id, Request r) {
        Formateur current = find(id);
        ensureEmailAvailable(r.email(), current.userId());
        jdbc.update("""
                update users set first_name = ?, last_name = ?, email = ?, updated_at = now() where id = ?
                """, r.firstName().trim(), r.lastName().trim(), r.email().trim().toLowerCase(), current.userId());
        if (Sql.hasText(r.password())) {
            jdbc.update("update users set password = ? where id = ?", encoder.encode(r.password()), current.userId());
        }
        jdbc.update("""
                update formateurs set specialite = ?, telephone = ?, disponibilite = coalesce(cast(? as varchar), disponibilite),
                       updated_at = now()
                 where id = ?
                """, blankToNull(r.specialite()), blankToNull(r.telephone()), r.disponibilite(), id);
        return find(id);
    }

    @Transactional
    public void delete(long id) {
        Formateur current = find(id);
        // Les formations et sessions du formateur sont conservées (FK en SET NULL).
        jdbc.update("delete from users where id = ?", current.userId());
    }

    // ── internes ────────────────────────────────────────────────

    private Formateur find(long id) {
        Map<Long, NextSession> next = nextSessions();
        List<Formateur> found = jdbc.query(SELECT + " where fo.id = ?", (rs, i) -> new Formateur(
                rs.getLong("id"), rs.getLong("user_id"), rs.getString("first_name"), rs.getString("last_name"),
                rs.getString("email"), rs.getString("specialite"), rs.getString("telephone"),
                rs.getString("disponibilite"), rs.getLong("nb_formations"), next.get(rs.getLong("id"))), id);
        if (found.isEmpty()) {
            throw ApiException.notFound("Formateur introuvable");
        }
        return found.get(0);
    }

    private Map<Long, NextSession> nextSessions() {
        Map<Long, NextSession> map = new HashMap<>();
        jdbc.query("""
                select distinct on (s.formateur_id) s.formateur_id, s.id, f.titre, s.date_debut, s.date_fin, s.lieu
                  from sessions s join formations f on f.id = s.formation_id
                 where s.formateur_id is not null and s.date_fin >= current_date
                   and s.statut in ('A_VENIR', 'EN_COURS', 'CONFIRMEE')
                 order by s.formateur_id, s.date_debut
                """, rs -> {
            map.put(rs.getLong("formateur_id"), new NextSession(rs.getLong("id"), rs.getString("titre"),
                    Sql.date(rs, "date_debut"), Sql.date(rs, "date_fin"), rs.getString("lieu")));
        });
        return map;
    }

    private void ensureEmailAvailable(String email, Long exceptUserId) {
        Long n = jdbc.queryForObject(
                "select count(*) from users where lower(email) = lower(?) and id <> ?", Long.class,
                email.trim(), exceptUserId == null ? -1L : exceptUserId);
        if (n != null && n > 0) {
            throw ApiException.conflict("Cet e-mail est déjà utilisé");
        }
    }

    private static String blankToNull(String s) {
        return s == null || s.isBlank() ? null : s.trim();
    }
}
