package com.formagest.participant;

import com.formagest.common.ApiException;
import com.formagest.common.Sql;
import com.formagest.participant.ParticipantDtos.Dossier;
import com.formagest.participant.ParticipantDtos.Entreprise;
import com.formagest.participant.ParticipantDtos.EntrepriseRequest;
import com.formagest.participant.ParticipantDtos.HistoryLine;
import com.formagest.participant.ParticipantDtos.Participant;
import com.formagest.participant.ParticipantDtos.ParticipantPage;
import com.formagest.participant.ParticipantDtos.Request;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.RowMapper;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
public class ParticipantService {

    private static final String SELECT = """
            select p.id, p.user_id, u.first_name, u.last_name, u.email, p.entreprise_id, e.nom as entreprise_nom,
                   p.telephone, p.ville, p.statut,
                   (select count(*) from inscriptions i where i.participant_id = p.id and i.statut = 'VALIDEE') as nb_formations,
                   (select max(i.date_inscription) from inscriptions i where i.participant_id = p.id) as last_activity
              from participants p
              join users u on u.id = p.user_id
              left join entreprises e on e.id = p.entreprise_id
            """;

    private static final RowMapper<Participant> MAPPER = (rs, i) -> new Participant(
            rs.getLong("id"), rs.getLong("user_id"), rs.getString("first_name"), rs.getString("last_name"),
            rs.getString("email"), Sql.longOrNull(rs, "entreprise_id"), rs.getString("entreprise_nom"),
            rs.getString("telephone"), rs.getString("ville"), rs.getString("statut"), rs.getLong("nb_formations"));

    private final JdbcTemplate jdbc;
    private final PasswordEncoder encoder;

    public ParticipantService(JdbcTemplate jdbc, PasswordEncoder encoder) {
        this.jdbc = jdbc;
        this.encoder = encoder;
    }

    public ParticipantPage search(String search, Long entrepriseId, String statut, int page, int size) {
        int safeSize = Math.min(Math.max(size, 1), 500);
        int safePage = Math.max(page, 0);

        Sql.Where where = new Sql.Where();
        String like = Sql.likePattern(search);
        if (like != null) {
            where.and("(lower(u.first_name || ' ' || u.last_name) like ? or lower(u.email) like ?)", like, like);
        }
        if (entrepriseId != null) {
            where.and("p.entreprise_id = ?", entrepriseId);
        }
        if (Sql.hasText(statut)) {
            where.and("p.statut = ?", statut);
        }

        Long total = jdbc.queryForObject(
                "select count(*) from participants p join users u on u.id = p.user_id" + where.sql(),
                Long.class, where.args());
        // Tri : activité récente (dernière inscription) puis création.
        List<Participant> items = jdbc.query(
                SELECT + where.sql() + " order by last_activity desc nulls last, p.id desc limit ? offset ?",
                MAPPER, where.argsWith(safeSize, safePage * safeSize));
        return new ParticipantPage(items, total == null ? 0 : total, safePage, safeSize);
    }

    public Dossier dossier(long id) {
        Participant participant = find(id);
        List<HistoryLine> history = jdbc.query("""
                select s.id as session_id, f.titre, s.date_debut, s.date_fin, s.statut as session_statut,
                       i.statut as inscription_statut, ev.resultat, ev.note
                  from inscriptions i
                  join sessions s on s.id = i.session_id
                  join formations f on f.id = s.formation_id
                  left join evaluations ev on ev.inscription_id = i.id
                 where i.participant_id = ? and i.statut <> 'ANNULEE'
                 order by s.date_debut desc limit 20
                """, (rs, n) -> new HistoryLine(rs.getLong("session_id"), rs.getString("titre"),
                Sql.date(rs, "date_debut"), Sql.date(rs, "date_fin"), rs.getString("session_statut"),
                rs.getString("inscription_statut"), rs.getString("resultat"), rs.getBigDecimal("note")), id);
        return new Dossier(participant, history);
    }

    @Transactional
    public Participant create(Request r) {
        if (!Sql.hasText(r.password())) {
            throw ApiException.badRequest("Le mot de passe provisoire est obligatoire");
        }
        ensureEmailAvailable(r.email(), null);
        checkEntreprise(r.entrepriseId());
        String statut = r.statut() == null ? "ACTIF" : r.statut();
        Long userId = jdbc.queryForObject("""
                insert into users (first_name, last_name, email, password, role, enabled)
                values (?, ?, ?, ?, 'APPRENANT', ?) returning id
                """, Long.class, r.firstName().trim(), r.lastName().trim(), r.email().trim().toLowerCase(),
                encoder.encode(r.password()), "ACTIF".equals(statut));
        Long id = jdbc.queryForObject("""
                insert into participants (user_id, entreprise_id, telephone, ville, statut)
                values (?, ?, ?, ?, ?) returning id
                """, Long.class, userId, r.entrepriseId(), blankToNull(r.telephone()), blankToNull(r.ville()), statut);
        return find(id);
    }

    @Transactional
    public Participant update(long id, Request r) {
        Participant current = find(id);
        ensureEmailAvailable(r.email(), current.userId());
        checkEntreprise(r.entrepriseId());
        String statut = r.statut() == null ? current.statut() : r.statut();
        jdbc.update("""
                update users set first_name = ?, last_name = ?, email = ?, enabled = ?, updated_at = now() where id = ?
                """, r.firstName().trim(), r.lastName().trim(), r.email().trim().toLowerCase(),
                "ACTIF".equals(statut), current.userId());
        if (Sql.hasText(r.password())) {
            jdbc.update("update users set password = ? where id = ?", encoder.encode(r.password()), current.userId());
        }
        jdbc.update("""
                update participants set entreprise_id = ?, telephone = ?, ville = ?, statut = ?, updated_at = now()
                 where id = ?
                """, r.entrepriseId(), blankToNull(r.telephone()), blankToNull(r.ville()), statut, id);
        return find(id);
    }

    @Transactional
    public void delete(long id) {
        Participant current = find(id);
        Long inscriptions = jdbc.queryForObject("select count(*) from inscriptions where participant_id = ?", Long.class, id);
        if (inscriptions != null && inscriptions > 0) {
            throw ApiException.conflict(
                    "Ce participant a des inscriptions : passez-le en inactif plutôt que de le supprimer.");
        }
        jdbc.update("delete from users where id = ?", current.userId());
    }

    // ── entreprises ─────────────────────────────────────────────

    public List<Entreprise> entreprises() {
        return jdbc.query("select id, nom, secteur, ville from entreprises order by nom",
                (rs, i) -> new Entreprise(rs.getLong("id"), rs.getString("nom"), rs.getString("secteur"),
                        rs.getString("ville")));
    }

    public Entreprise createEntreprise(EntrepriseRequest r) {
        Long exists = jdbc.queryForObject("select count(*) from entreprises where lower(nom) = lower(?)", Long.class,
                r.nom().trim());
        if (exists != null && exists > 0) {
            throw ApiException.conflict("Cette entreprise existe déjà");
        }
        Long id = jdbc.queryForObject(
                "insert into entreprises (nom, secteur, ville) values (?, ?, ?) returning id", Long.class,
                r.nom().trim(), blankToNull(r.secteur()), blankToNull(r.ville()));
        return new Entreprise(id, r.nom().trim(), blankToNull(r.secteur()), blankToNull(r.ville()));
    }

    // ── internes ────────────────────────────────────────────────

    private Participant find(long id) {
        List<Participant> found = jdbc.query(SELECT + " where p.id = ?", MAPPER, id);
        if (found.isEmpty()) {
            throw ApiException.notFound("Participant introuvable");
        }
        return found.get(0);
    }

    private void checkEntreprise(Long entrepriseId) {
        if (entrepriseId == null) {
            return;
        }
        Long n = jdbc.queryForObject("select count(*) from entreprises where id = ?", Long.class, entrepriseId);
        if (n == null || n == 0) {
            throw ApiException.badRequest("Entreprise introuvable");
        }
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
