package com.formagest.formation;

import com.formagest.common.ApiException;
import com.formagest.common.Codes;
import com.formagest.common.Sql;
import com.formagest.formation.FormationDtos.Counts;
import com.formagest.formation.FormationDtos.Formation;
import com.formagest.formation.FormationDtos.FormationPage;
import com.formagest.formation.FormationDtos.Request;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.RowMapper;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
public class FormationService {

    private static final String SELECT = """
            select f.id, f.code, f.titre, f.description, f.categorie_id, c.nom as categorie_nom, f.niveau,
                   f.duree_heures, f.prix_ht, f.format, f.statut, f.formateur_id,
                   u.first_name, u.last_name, fo.specialite
              from formations f
              left join categories c on c.id = f.categorie_id
              left join formateurs fo on fo.id = f.formateur_id
              left join users u on u.id = fo.user_id
            """;

    private static final RowMapper<Formation> MAPPER = (rs, i) -> new Formation(
            rs.getLong("id"), rs.getString("code"), rs.getString("titre"), rs.getString("description"),
            Sql.longOrNull(rs, "categorie_id"), rs.getString("categorie_nom"), rs.getString("niveau"),
            rs.getInt("duree_heures"), rs.getBigDecimal("prix_ht"), rs.getString("format"), rs.getString("statut"),
            Sql.longOrNull(rs, "formateur_id"),
            Sql.fullName(rs.getString("first_name"), rs.getString("last_name")),
            rs.getString("specialite"));

    private final JdbcTemplate jdbc;

    public FormationService(JdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    public FormationPage search(String search, Long categorieId, Long formateurId, String statut, int page, int size) {
        int safeSize = Math.min(Math.max(size, 1), 500);
        int safePage = Math.max(page, 0);

        Sql.Where where = new Sql.Where();
        String like = Sql.likePattern(search);
        if (like != null) {
            where.and("(lower(f.titre) like ? or lower(f.code) like ?)", like, like);
        }
        if (categorieId != null) {
            where.and("f.categorie_id = ?", categorieId);
        }
        if (formateurId != null) {
            where.and("f.formateur_id = ?", formateurId);
        }
        if (Sql.hasText(statut)) {
            where.and("f.statut = ?", statut);
        }

        Long total = jdbc.queryForObject("select count(*) from formations f" + where.sql(), Long.class, where.args());
        List<Formation> items = jdbc.query(
                SELECT + where.sql() + " order by f.created_at desc, f.id desc limit ? offset ?",
                MAPPER, where.argsWith(safeSize, safePage * safeSize));

        Counts counts = jdbc.queryForObject("""
                select count(*), count(*) filter (where statut = 'PUBLIEE'), count(*) filter (where statut = 'BROUILLON')
                  from formations
                """, (rs, i) -> new Counts(rs.getLong(1), rs.getLong(2), rs.getLong(3)));

        return new FormationPage(items, total == null ? 0 : total, safePage, safeSize, counts);
    }

    public Formation get(long id) {
        List<Formation> found = jdbc.query(SELECT + " where f.id = ?", MAPPER, id);
        if (found.isEmpty()) {
            throw ApiException.notFound("Formation introuvable");
        }
        return found.get(0);
    }

    @Transactional
    public Formation create(Request r) {
        checkReferences(r);
        String code = Codes.formationCode(r.titre(), r.dureeHeures(), this::codeExists);
        Long id = jdbc.queryForObject("""
                insert into formations (code, titre, description, categorie_id, niveau, duree_heures, prix_ht,
                                        format, statut, formateur_id)
                values (?, ?, ?, ?, ?, ?, ?, ?, ?, ?) returning id
                """, Long.class,
                code, r.titre().trim(), r.description().trim(), r.categorieId(), r.niveau(), r.dureeHeures(),
                r.prixHt(), r.format(), r.statut() == null ? "BROUILLON" : r.statut(), r.formateurId());
        return get(id);
    }

    @Transactional
    public Formation update(long id, Request r) {
        checkReferences(r);
        int rows = jdbc.update("""
                update formations
                   set titre = ?, description = ?, categorie_id = ?, niveau = ?, duree_heures = ?, prix_ht = ?,
                       format = ?, statut = coalesce(cast(? as varchar), statut), formateur_id = ?, updated_at = now()
                 where id = ?
                """,
                r.titre().trim(), r.description().trim(), r.categorieId(), r.niveau(), r.dureeHeures(), r.prixHt(),
                r.format(), r.statut(), r.formateurId(), id);
        if (rows == 0) {
            throw ApiException.notFound("Formation introuvable");
        }
        return get(id);
    }

    public Formation updateStatut(long id, String statut) {
        int rows = jdbc.update("update formations set statut = ?, updated_at = now() where id = ?", statut, id);
        if (rows == 0) {
            throw ApiException.notFound("Formation introuvable");
        }
        return get(id);
    }

    public void delete(long id) {
        Long sessions = jdbc.queryForObject("select count(*) from sessions where formation_id = ?", Long.class, id);
        if (sessions != null && sessions > 0) {
            throw ApiException.conflict(
                    "Cette formation possède des sessions : suppression impossible. Passez-la en brouillon pour la retirer du catalogue.");
        }
        int rows = jdbc.update("delete from formations where id = ?", id);
        if (rows == 0) {
            throw ApiException.notFound("Formation introuvable");
        }
    }

    private boolean codeExists(String code) {
        Long n = jdbc.queryForObject("select count(*) from formations where code = ?", Long.class, code);
        return n != null && n > 0;
    }

    private void checkReferences(Request r) {
        Long categories = jdbc.queryForObject("select count(*) from categories where id = ?", Long.class, r.categorieId());
        if (categories == null || categories == 0) {
            throw ApiException.badRequest("Catégorie introuvable");
        }
        Long formateurs = jdbc.queryForObject("select count(*) from formateurs where id = ?", Long.class, r.formateurId());
        if (formateurs == null || formateurs == 0) {
            throw ApiException.badRequest("Formateur introuvable");
        }
    }
}
