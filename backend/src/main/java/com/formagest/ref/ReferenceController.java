package com.formagest.ref;

import com.formagest.participant.ParticipantDtos.Entreprise;
import com.formagest.participant.ParticipantDtos.EntrepriseRequest;
import com.formagest.participant.ParticipantService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.Map;

/** Listes de référence (catégories, entreprises) et statistiques publiques de la page de connexion. */
@RestController
@RequestMapping("/api")
public class ReferenceController {

    public record Categorie(long id, String nom, String description, String couleur) {
    }

    private final JdbcTemplate jdbc;
    private final ParticipantService participants;

    public ReferenceController(JdbcTemplate jdbc, ParticipantService participants) {
        this.jdbc = jdbc;
        this.participants = participants;
    }

    @GetMapping("/categories")
    public List<Categorie> categories() {
        return jdbc.query("select id, nom, description, couleur from categories order by nom",
                (rs, i) -> new Categorie(rs.getLong("id"), rs.getString("nom"), rs.getString("description"),
                        rs.getString("couleur")));
    }

    @GetMapping("/entreprises")
    public List<Entreprise> entreprises() {
        return participants.entreprises();
    }

    @PostMapping("/entreprises")
    public ResponseEntity<Entreprise> createEntreprise(@Valid @RequestBody EntrepriseRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(participants.createEntreprise(request));
    }

    /** Public : chiffres affichés sur la page de connexion. */
    @GetMapping("/public/stats")
    public Map<String, Long> publicStats() {
        Long formations = jdbc.queryForObject("select count(*) from formations where statut = 'PUBLIEE'", Long.class);
        Long apprenants = jdbc.queryForObject("select count(*) from participants where statut = 'ACTIF'", Long.class);
        return Map.of("formationsPubliees", formations == null ? 0L : formations,
                "apprenantsActifs", apprenants == null ? 0L : apprenants);
    }
}
