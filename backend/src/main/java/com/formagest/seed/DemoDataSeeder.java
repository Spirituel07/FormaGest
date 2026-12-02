package com.formagest.seed;

import com.formagest.common.Codes;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.support.TransactionTemplate;

import java.math.BigDecimal;
import java.security.SecureRandom;
import java.text.Normalizer;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.YearMonth;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Random;
import java.util.Set;

/**
 * Données de démonstration inspirées de la maquette. Exécuté uniquement si app.seed.enabled=true
 * et si la table users est vide. Les dates sont relatives à aujourd'hui pour que le tableau de bord,
 * les sessions "en cours" et les prochaines sessions soient toujours cohérents.
 */
@Component
public class DemoDataSeeder implements ApplicationRunner {

    private static final Logger log = LoggerFactory.getLogger(DemoDataSeeder.class);

    private static final String[] FIRST = {"Julien", "Manon", "Théo", "Clara", "Romain", "Laura", "Alexandre",
            "Camille", "Pauline", "Maxence", "Élodie", "Quentin", "Marion", "Baptiste"};
    private static final String[] LAST = {"Durand", "Lambert", "Girard", "André", "Mercier", "Blanc", "Guérin",
            "Boyer", "Garnier", "Faure", "Rousseau", "Vincent", "Muller", "Lemaire"};

    private final JdbcTemplate jdbc;
    private final PasswordEncoder encoder;
    private final TransactionTemplate tx;
    private final boolean enabled;
    private final String configuredPassword;

    private final Random rnd = new Random(42);
    private final Map<Long, String> formationCodes = new HashMap<>();
    private final Map<Long, Long> formationFormateur = new HashMap<>();
    private long adminId;
    private int attestationCounter = 0;

    public DemoDataSeeder(JdbcTemplate jdbc, PasswordEncoder encoder, PlatformTransactionManager txManager,
                          @Value("${app.seed.enabled}") boolean enabled,
                          @Value("${app.seed.password:}") String configuredPassword) {
        this.jdbc = jdbc;
        this.encoder = encoder;
        this.tx = new TransactionTemplate(txManager);
        this.enabled = enabled;
        this.configuredPassword = configuredPassword;
    }

    @Override
    public void run(ApplicationArguments args) {
        if (!enabled) {
            return;
        }
        Long users = jdbc.queryForObject("select count(*) from users", Long.class);
        if (users != null && users > 0) {
            return;
        }
        String password = configuredPassword;
        if (password == null || password.isBlank()) {
            password = randomPassword();
            log.warn("SEED_PASSWORD absent : mot de passe généré pour les comptes de démonstration : {}", password);
        }
        String hash = encoder.encode(password);
        final String finalHash = hash;
        tx.executeWithoutResult(status -> seed(finalHash));
        log.info("Données de démonstration créées. Compte administrateur : camille.martin@academieforma.fr");
    }

    // ═══════════════════════════════════════════════════════════

    private void seed(String hash) {
        LocalDate today = LocalDate.now();

        adminId = insertUser("Camille", "Martin", "camille.martin@academieforma.fr", hash, "ADMIN");

        // Catégories
        Map<String, Long> cat = new HashMap<>();
        cat.put("Bureautique", insertCategorie("Bureautique", "Outils bureautiques et productivité", "#2F6FED"));
        cat.put("Gestion de projet", insertCategorie("Gestion de projet", "Méthodes et pilotage de projet", "#7C5CFA"));
        cat.put("Communication", insertCategorie("Communication", "Expression orale et relations", "#E58A1F"));
        cat.put("Analyse de données", insertCategorie("Analyse de données", "Données et outils décisionnels", "#1C9B6C"));
        cat.put("Management", insertCategorie("Management", "Encadrement et leadership", "#D9467A"));
        cat.put("Conformité", insertCategorie("Conformité", "Réglementation et protection des données", "#4B5B7A"));

        // Entreprises
        long novatech = insertEntreprise("Novatech", "Informatique", "Paris");
        long altis = insertEntreprise("Altis Conseil", "Conseil", "Lyon");
        long horizon = insertEntreprise("Horizon", "Industrie", "Lyon");
        long meridia = insertEntreprise("Méridia", "Services", "Paris");
        long[] entreprises = {novatech, altis, horizon, meridia};
        String[] domains = {"novatech.fr", "altis.fr", "horizon.fr", "meridia.fr"};

        // Formateurs
        Map<String, Long> fo = new HashMap<>();
        fo.put("Sophie", insertFormateur("Sophie", "Laurent", "s.laurent", hash, "Bureautique & productivité", "01 42 00 10 01", "EN_SESSION"));
        fo.put("Thomas", insertFormateur("Thomas", "Bernard", "t.bernard", hash, "Gestion de projet & agilité", "01 42 00 10 02", "DISPONIBLE"));
        fo.put("Julie", insertFormateur("Julie", "Moreau", "j.moreau", hash, "Communication & expression", "01 42 00 10 03", "DISPONIBLE"));
        fo.put("Nicolas", insertFormateur("Nicolas", "Petit", "n.petit", hash, "Données & outils décisionnels", "01 42 00 10 04", "DISPONIBLE"));
        fo.put("Claire", insertFormateur("Claire", "Dubois", "c.dubois", hash, "Management & leadership", "01 42 00 10 05", "DISPONIBLE"));
        fo.put("Antoine", insertFormateur("Antoine", "Garcia", "a.garcia", hash, "Conformité & protection des données", "01 42 00 10 06", "DISPONIBLE"));

        // Formations (14 : 12 publiées, 2 brouillons)
        String excelDesc = "Maîtrisez les fonctionnalités avancées d'Excel : tableaux croisés dynamiques, formules complexes et "
                + "automatisation. Une formation pratique pour analyser vos données et gagner en efficacité au quotidien.";
        long excelAvance = insertFormation("EXC-014", "Excel avancé", excelDesc, cat.get("Bureautique"), "PERFECTIONNEMENT", 14, "690.00", "PRESENTIEL", "PUBLIEE", fo.get("Sophie"));
        long agile = insertFormation("AGI-014", "Gestion de projet agile", "Pilotez vos projets avec les méthodes agiles : cadrage, itérations, rituels et indicateurs.", cat.get("Gestion de projet"), "FONDAMENTAUX", 14, "890.00", "PRESENTIEL", "PUBLIEE", fo.get("Thomas"));
        long parole = insertFormation("PAR-014", "Prise de parole en public", "Gagnez en aisance à l'oral : structurer son message, gérer le stress et capter son auditoire.", cat.get("Communication"), "FONDAMENTAUX", 14, "790.00", "PRESENTIEL", "PUBLIEE", fo.get("Julie"));
        long powerBi = insertFormation("PBI-021", "Power BI : les fondamentaux", "Concevez vos premiers tableaux de bord : import, modélisation, visualisations et publication.", cat.get("Analyse de données"), "FONDAMENTAUX", 21, "1190.00", "DISTANCE", "PUBLIEE", fo.get("Nicolas"));
        long management = insertFormation("MAN-014", "Management d'équipe", "Les fondamentaux du manager : posture, délégation, feedback et animation d'équipe.", cat.get("Management"), "PERFECTIONNEMENT", 14, "950.00", "PRESENTIEL", "PUBLIEE", fo.get("Claire"));
        long rgpd = insertFormation("RGP-007", "RGPD au quotidien", "Appliquez le RGPD dans vos pratiques : registre, droits des personnes, bonnes pratiques.", cat.get("Conformité"), "FONDAMENTAUX", 7, "490.00", "DISTANCE", "PUBLIEE", fo.get("Antoine"));
        insertFormation("EXC-007", "Excel : les fondamentaux", "Prenez en main Excel : saisie, formules de base, mise en forme et graphiques.", cat.get("Bureautique"), "FONDAMENTAUX", 7, "390.00", "PRESENTIEL", "BROUILLON", fo.get("Sophie"));
        insertFormation("COM-014", "Communication bienveillante", "Adoptez une communication claire et respectueuse pour désamorcer les tensions.", cat.get("Communication"), "FONDAMENTAUX", 14, "790.00", "PRESENTIEL", "BROUILLON", fo.get("Julie"));
        long pbiPerf = insertFormation("PBI-014", "Power BI : perfectionnement", "DAX, modèles avancés et optimisation de vos rapports Power BI.", cat.get("Analyse de données"), "PERFECTIONNEMENT", 14, "990.00", "HYBRIDE", "PUBLIEE", fo.get("Nicolas"));
        long leadership = insertFormation("MAN-021", "Leadership et posture managériale", "Développez votre leadership et fédérez vos équipes autour d'une vision commune.", cat.get("Management"), "EXPERT", 21, "1290.00", "PRESENTIEL", "PUBLIEE", fo.get("Claire"));
        long conflits = insertFormation("GER-007", "Gérer les conflits", "Repérez, comprenez et résolvez les situations conflictuelles au travail.", cat.get("Communication"), "PERFECTIONNEMENT", 7, "450.00", "PRESENTIEL", "PUBLIEE", fo.get("Julie"));
        long scrum = insertFormation("SCR-021", "Scrum Master : initiation", "Rôles, événements et artefacts de Scrum, avec mises en situation.", cat.get("Gestion de projet"), "FONDAMENTAUX", 21, "1090.00", "HYBRIDE", "PUBLIEE", fo.get("Thomas"));
        long securite = insertFormation("SEC-014", "Sécurité des données", "Protégez les données de votre organisation : risques, mesures et réflexes essentiels.", cat.get("Conformité"), "PERFECTIONNEMENT", 14, "750.00", "PRESENTIEL", "PUBLIEE", fo.get("Antoine"));
        long sql = insertFormation("SQL-021", "SQL pour l'analyse", "Interrogez et analysez vos données avec SQL : jointures, agrégats, fenêtres.", cat.get("Analyse de données"), "PERFECTIONNEMENT", 21, "1150.00", "DISTANCE", "PUBLIEE", fo.get("Nicolas"));
        List<Long> published = List.of(excelAvance, agile, parole, powerBi, management, rgpd, pbiPerf, leadership,
                conflits, scrum, securite, sql);

        // Participants : 12 issus de la maquette + 28 générés
        String[][] named = {
                {"Amélie", "Robert", "0"}, {"Lucas", "Martin", "0"}, {"Emma", "Dubois", "1"}, {"Hugo", "Bernard", "2"},
                {"Léa", "Petit", "1"}, {"Gabriel", "Moreau", "0"}, {"Chloé", "Lefebvre", "2"}, {"Louis", "Garcia", "3"},
                {"Inès", "Roux", "1"}, {"Nathan", "Fontaine", "0"}, {"Sarah", "Chevalier", "3"}, {"Maxime", "François", "2"}};
        List<Long> pids = new ArrayList<>();
        Set<String> usedEmails = new java.util.HashSet<>();
        for (int i = 0; i < named.length; i++) {
            int e = Integer.parseInt(named[i][2]);
            String phone = i == 0 ? "06 72 45 18 90" : phone();
            pids.add(insertParticipant(named[i][0], named[i][1], entreprises[e], domains[e], hash, phone,
                    i % 3 == 0 ? "Paris" : "Lyon", usedEmails));
        }
        for (int i = 0; i < 28; i++) {
            int e = i % 4;
            String ln = LAST[(i * 5 + i / 14) % 14];
            pids.add(insertParticipant(FIRST[i % 14], ln, entreprises[e], domains[e], hash, phone(),
                    i % 2 == 0 ? "Paris" : "Lyon", usedEmails));
        }
        int np = pids.size();

        // ── Sessions passées (terminées) avec présences, évaluations et attestations ──
        // Gestion de projet agile : 12 inscrits, 11 présents, moyenne 16,3 (comme la maquette)
        long sAgile = insertSession(agile, fo.get("Thomas"), today.minusDays(70), today.minusDays(69), "Lyon", "Salle 2", 14, "TERMINEE");
        int[] notes = {17, 16, 18, 14, 16, 15, 18, 13, 19, 16, 17};
        for (int i = 0; i < 12; i++) {
            long insc = addInscription(pids.get(i), sAgile, "VALIDEE", today.minusDays(95 + i).atTime(10, 0));
            if (i < 11) {
                addPresence(insc, true, today.minusDays(69).atTime(17, 12));
                addEvaluation(insc, BigDecimal.valueOf(notes[i]), 10, today.minusDays(69).atTime(17, 30));
            } else {
                addPresence(insc, false, today.minusDays(69).atTime(17, 12));
                addEvaluation(insc, null, 10, null);
            }
        }
        // RGPD (il y a 5 mois environ) : Amélie réussit avec 18/20
        long sRgpd = insertSession(rgpd, fo.get("Antoine"), today.minusDays(150), today.minusDays(150), "À distance", null, 20, "TERMINEE");
        completeSession(sRgpd, listOf(pids, 0, 1, 12, 13, 14, 15, 16, 17, 18, 19), 18, today.minusDays(150), true);

        // Historique mensuel (pour le graphique et les indicateurs) : cette année et l'année précédente
        int cycle = 0;
        for (int k = 1; k <= 11; k++) {
            seedHistoricalMonth(YearMonth.from(today).minusMonths(k), published, pids, np, cycle++);
        }
        for (int k = 0; k <= 11; k++) {
            seedHistoricalMonth(YearMonth.from(today).minusYears(1).minusMonths(k), published, pids, np, cycle++);
        }

        // ── Sessions à venir / en cours ──
        long s1 = insertSession(excelAvance, fo.get("Sophie"), today, today.plusDays(1), "Paris", "Salle A", 14, "EN_COURS");
        long s2 = insertSession(agile, fo.get("Thomas"), today.plusDays(3), today.plusDays(4), "Lyon", "Salle 2", 18, "CONFIRMEE");
        long s3 = insertSession(parole, fo.get("Julie"), today.plusDays(8), today.plusDays(9), "Paris", "Salle B", 12, "CONFIRMEE");
        long s4 = insertSession(powerBi, fo.get("Nicolas"), today.plusDays(14), today.plusDays(16), "À distance", null, 15, "CONFIRMEE");
        long s5 = insertSession(management, fo.get("Claire"), today.plusDays(17), today.plusDays(18), "Lyon", "Salle 1", 16, "CONFIRMEE");
        long s6 = insertSession(rgpd, fo.get("Antoine"), today.plusDays(21), today.plusDays(21), "À distance", null, 20, "CONFIRMEE");

        long[] upcoming = {s1, s2, s3, s4, s5, s6};
        int[] validated = {12, 16, 10, 13, 11, 14};
        LocalDate[] starts = {today, today.plusDays(3), today.plusDays(8), today.plusDays(14), today.plusDays(17), today.plusDays(21)};
        // Cas particuliers (index de participant → statut) par session
        List<Map<Integer, String>> specials = new ArrayList<>();
        for (int i = 0; i < 6; i++) {
            specials.add(new HashMap<>());
        }
        specials.get(0).put(30, "ANNULEE");
        specials.get(1).put(3, "EN_ATTENTE");
        specials.get(2).put(20, "EN_ATTENTE");
        specials.get(2).put(31, "ANNULEE");
        specials.get(3).put(5, "EN_ATTENTE");
        specials.get(4).put(21, "EN_ATTENTE");
        specials.get(4).put(6, "ANNULEE");
        specials.get(5).put(22, "ANNULEE");

        for (int k = 0; k < upcoming.length; k++) {
            Map<Integer, String> sp = specials.get(k);
            int offset = k == 0 ? 0 : (k * 7) % np;
            int taken = 0;
            for (int j = 0; taken < validated[k] && j < np; j++) {
                int idx = (offset + j) % np;
                if (sp.containsKey(idx)) {
                    continue;
                }
                addInscription(pids.get(idx), upcoming[k], "VALIDEE",
                        starts[k].minusDays(3 + (idx * 3) % 25).atTime(10, 0));
                taken++;
            }
            for (Map.Entry<Integer, String> e : sp.entrySet()) {
                addInscription(pids.get(e.getKey()), upcoming[k], e.getValue(),
                        starts[k].minusDays(3 + (e.getKey() * 3) % 25).atTime(11, 0));
            }
        }
    }

    // ── mois historique ─────────────────────────────────────────

    private void seedHistoricalMonth(YearMonth ym, List<Long> published, List<Long> pids, int np, int cycle) {
        long formationId = published.get(cycle % published.size());
        LocalDate start = ym.atDay(Math.min(15, ym.lengthOfMonth()));
        String[] lieux = {"Paris", "Lyon", "À distance"};
        String lieu = lieux[cycle % 3];
        long session = insertSession(formationId, formationFormateur.get(formationId), start, start.plusDays(1), lieu,
                "À distance".equals(lieu) ? null : "Salle " + (char) ('A' + cycle % 3), 16, "TERMINEE");
        int count = 8 + rnd.nextInt(9); // 8 à 16
        List<Long> chosen = new ArrayList<>();
        int offset = (cycle * 3) % np;
        for (int j = 0; j < count; j++) {
            chosen.add(pids.get((offset + j) % np));
        }
        completeSession(session, chosen, 12 + rnd.nextInt(5), start, true);
    }

    /** Inscrit les participants (validés), saisit présences et notes, et envoie les attestations. */
    private void completeSession(long sessionId, List<Long> participants, int baseNote, LocalDate start, boolean sendAttestations) {
        int seuil = 10;
        for (int i = 0; i < participants.size(); i++) {
            long insc = addInscription(participants.get(i), sessionId, "VALIDEE",
                    start.minusDays(7 + rnd.nextInt(34)).atTime(10, 0));
            boolean present = rnd.nextInt(100) >= 8;
            addPresence(insc, present, start.plusDays(1).atTime(17, 10));
            if (!present) {
                addEvaluation(insc, null, seuil, null);
                continue;
            }
            int note = Math.max(6, Math.min(20, baseNote + rnd.nextInt(7) - 3));
            addEvaluation(insc, BigDecimal.valueOf(note), seuil, start.plusDays(1).atTime(17, 30));
            if (sendAttestations && note >= seuil) {
                addAttestation(insc, start.plusDays(1).atTime(18, 0), start.plusDays(3).atTime(9, 0));
            }
        }
    }

    // ── insertions ──────────────────────────────────────────────

    private long insertUser(String first, String last, String email, String hash, String role) {
        Long id = jdbc.queryForObject(
                "insert into users (first_name, last_name, email, password, role) values (?, ?, ?, ?, ?) returning id",
                Long.class, first, last, email, hash, role);
        return id;
    }

    private long insertCategorie(String nom, String description, String couleur) {
        Long id = jdbc.queryForObject(
                "insert into categories (nom, description, couleur) values (?, ?, ?) returning id",
                Long.class, nom, description, couleur);
        return id;
    }

    private long insertEntreprise(String nom, String secteur, String ville) {
        Long id = jdbc.queryForObject(
                "insert into entreprises (nom, secteur, ville) values (?, ?, ?) returning id",
                Long.class, nom, secteur, ville);
        return id;
    }

    private long insertFormateur(String first, String last, String emailLocal, String hash, String specialite,
                                 String telephone, String disponibilite) {
        long userId = insertUser(first, last, emailLocal + "@academieforma.fr", hash, "FORMATEUR");
        Long id = jdbc.queryForObject(
                "insert into formateurs (user_id, specialite, telephone, disponibilite) values (?, ?, ?, ?) returning id",
                Long.class, userId, specialite, telephone, disponibilite);
        return id;
    }

    private long insertParticipant(String first, String last, long entrepriseId, String domain, String hash,
                                   String phone, String ville, Set<String> usedEmails) {
        String base = slug(first) + "." + slug(last) + "@" + domain;
        String email = base;
        int n = 2;
        while (!usedEmails.add(email)) {
            email = slug(first) + "." + slug(last) + n++ + "@" + domain;
        }
        long userId = insertUser(first, last, email, hash, "APPRENANT");
        Long id = jdbc.queryForObject(
                "insert into participants (user_id, entreprise_id, telephone, ville) values (?, ?, ?, ?) returning id",
                Long.class, userId, entrepriseId, phone, ville);
        return id;
    }

    private long insertFormation(String code, String titre, String description, long categorieId, String niveau,
                                 int heures, String prix, String format, String statut, long formateurId) {
        Long id = jdbc.queryForObject("""
                insert into formations (code, titre, description, categorie_id, niveau, duree_heures, prix_ht, format, statut, formateur_id)
                values (?, ?, ?, ?, ?, ?, ?, ?, ?, ?) returning id
                """, Long.class, code, titre, description, categorieId, niveau, heures, new BigDecimal(prix), format,
                statut, formateurId);
        formationCodes.put(id, code);
        formationFormateur.put(id, formateurId);
        return id;
    }

    private long insertSession(long formationId, Long formateurId, LocalDate start, LocalDate end, String lieu,
                               String salle, int capacite, String statut) {
        String code = Codes.sessionCode(formationCodes.get(formationId), start, c -> {
            Long n = jdbc.queryForObject("select count(*) from sessions where code = ?", Long.class, c);
            return n != null && n > 0;
        });
        Long id = jdbc.queryForObject("""
                insert into sessions (code, formation_id, formateur_id, date_debut, date_fin, heure_debut, heure_fin,
                                      lieu, salle, capacite_max, statut, seuil_reussite)
                values (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, 10) returning id
                """, Long.class, code, formationId, formateurId, start, end, LocalTime.of(9, 0), LocalTime.of(17, 0),
                lieu, salle, capacite, statut);
        return id;
    }

    private long addInscription(long participantId, long sessionId, String statut, LocalDateTime date) {
        boolean validated = "VALIDEE".equals(statut);
        Long id = jdbc.queryForObject("""
                insert into inscriptions (participant_id, session_id, date_inscription, statut, validee_par, date_validation)
                values (?, ?, ?, ?, ?, ?) returning id
                """, Long.class, participantId, sessionId, date, statut,
                validated ? adminId : null, validated ? date.plusDays(1) : null);
        return id;
    }

    private void addPresence(long inscriptionId, boolean present, LocalDateTime when) {
        jdbc.update("""
                insert into presences (inscription_id, present, date_saisie, saisie_par, justification)
                values (?, ?, ?, ?, ?)
                """, inscriptionId, present, when, adminId, present ? null : "Absence à justifier");
    }

    private void addEvaluation(long inscriptionId, BigDecimal note, int seuil, LocalDateTime when) {
        String resultat = note == null ? "NON_EVALUE" : (note.intValue() >= seuil ? "REUSSITE" : "ECHEC");
        jdbc.update("""
                insert into evaluations (inscription_id, note, resultat, evaluee_par, date_evaluation)
                values (?, ?, ?, ?, ?)
                """, inscriptionId, note, resultat, note == null ? null : adminId, when);
    }

    private void addAttestation(long inscriptionId, LocalDateTime generated, LocalDateTime sent) {
        jdbc.update("""
                insert into attestations (inscription_id, numero, date_generation, date_envoi, envoye_par)
                values (?, ?, ?, ?, ?)
                """, inscriptionId, String.format("ATT-%s-%05d", generated.getYear(), ++attestationCounter),
                generated, sent, adminId);
    }

    // ── utilitaires ─────────────────────────────────────────────

    private static List<Long> listOf(List<Long> pids, int... indexes) {
        List<Long> out = new ArrayList<>();
        for (int i : indexes) {
            out.add(pids.get(i));
        }
        return out;
    }

    private String phone() {
        return String.format("06 %02d %02d %02d %02d", rnd.nextInt(100), rnd.nextInt(100), rnd.nextInt(100), rnd.nextInt(100));
    }

    private static String slug(String s) {
        return Normalizer.normalize(s, Normalizer.Form.NFD).replaceAll("\\p{M}", "")
                .toLowerCase().replaceAll("[^a-z0-9]", "");
    }

    private static String randomPassword() {
        String alphabet = "ABCDEFGHJKLMNPQRSTUVWXYZabcdefghijkmnpqrstuvwxyz23456789";
        SecureRandom random = new SecureRandom();
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < 14; i++) {
            sb.append(alphabet.charAt(random.nextInt(alphabet.length())));
        }
        return sb.toString();
    }
}
