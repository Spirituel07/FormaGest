package com.formagest.formagest.backend.config;

import com.formagest.formagest.backend.model.*;
import com.formagest.formagest.backend.model.enums.*;
import com.formagest.formagest.backend.repository.*;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.CommandLineRunner;
import org.springframework.context.annotation.Profile;
import org.springframework.core.annotation.Order;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

/**
 * Données de démonstration (profil dev uniquement) : catalogue, formateurs, participants,
 * sessions passées / en cours / à venir, inscriptions et évaluations.
 * Mot de passe de tous les comptes créés ici : Formagest2026!
 * Ne s'exécute que si aucune formation n'existe.
 */
@Slf4j
@Component
@Profile("dev")
@Order(20)
@RequiredArgsConstructor
public class DemoDataSeeder implements CommandLineRunner {

    private final CategorieRepository   categorieRepository;
    private final EntrepriseRepository  entrepriseRepository;
    private final UserRepository        userRepository;
    private final FormateurRepository   formateurRepository;
    private final ParticipantRepository participantRepository;
    private final FormationRepository   formationRepository;
    private final SessionRepository     sessionRepository;
    private final InscriptionRepository inscriptionRepository;
    private final EvaluationRepository  evaluationRepository;
    private final PresenceRepository    presenceRepository;
    private final PasswordEncoder       passwordEncoder;

    @Override
    @Transactional
    public void run(String... args) {
        if (formationRepository.count() > 0) {
            return;
        }
        String hash = passwordEncoder.encode("Formagest2026!");

        Categorie bureautique = cat("Bureautique", "Outils bureautiques et productivité", "#2F6FED");
        Categorie projet      = cat("Gestion de projet", "Méthodes et pilotage de projet", "#7C5CFA");
        Categorie com         = cat("Communication", "Expression orale et relations", "#E58A1F");
        Categorie data        = cat("Analyse de données", "Données et outils décisionnels", "#1C9B6C");

        Entreprise novatech = ent("Novatech", "Informatique", "Paris");
        Entreprise altis    = ent("Altis Conseil", "Conseil", "Lyon");
        Entreprise horizon  = ent("Horizon Santé", "Santé", "Nantes");
        List<Entreprise> entreprises = List.of(novatech, altis, horizon);

        Formateur sophie  = formateur("Sophie", "Durand", "sophie.durand", "Bureautique", hash);
        Formateur thomas  = formateur("Thomas", "Lefèvre", "thomas.lefevre", "Gestion de projet", hash);
        Formateur julie   = formateur("Julie", "Moreau", "julie.moreau", "Communication", hash);
        Formateur nicolas = formateur("Nicolas", "Petit", "nicolas.petit", "Data", hash);

        Formation excel = formation("EXC-014", "Excel avancé", "Formules, tableaux croisés dynamiques et automatisation.", bureautique, NiveauFormation.PERFECTIONNEMENT, 14, "690.00", FormatFormation.PRESENTIEL, StatutFormation.PUBLIEE, sophie);
        Formation agile = formation("AGI-014", "Gestion de projet agile", "Cadrage, itérations, rituels et indicateurs.", projet, NiveauFormation.FONDAMENTAUX, 14, "890.00", FormatFormation.PRESENTIEL, StatutFormation.PUBLIEE, thomas);
        Formation parole = formation("PAR-014", "Prise de parole en public", "Structurer son message, gérer le stress.", com, NiveauFormation.FONDAMENTAUX, 14, "790.00", FormatFormation.PRESENTIEL, StatutFormation.PUBLIEE, julie);
        Formation powerBi = formation("PBI-021", "Power BI : les fondamentaux", "Import, modélisation, visualisations.", data, NiveauFormation.FONDAMENTAUX, 21, "1190.00", FormatFormation.DISTANCE, StatutFormation.PUBLIEE, nicolas);
        formation("COM-014", "Communication bienveillante", "Désamorcer les tensions.", com, NiveauFormation.FONDAMENTAUX, 14, "790.00", FormatFormation.PRESENTIEL, StatutFormation.BROUILLON, julie);
        formation("SQL-021", "SQL pour l'analyse", "Jointures, agrégats, fenêtres.", data, NiveauFormation.PERFECTIONNEMENT, 21, "1150.00", FormatFormation.HYBRIDE, StatutFormation.PUBLIEE, nicolas);

        String[][] noms = {{"Amélie", "Robert"}, {"Karim", "Benali"}, {"Lucie", "Fontaine"}, {"Hugo", "Martin"},
                           {"Inès", "Girard"}, {"Paul", "Rousseau"}, {"Sarah", "Lambert"}, {"Yanis", "Colin"}};
        List<Participant> participants = new ArrayList<>();
        for (int i = 0; i < noms.length; i++) {
            participants.add(participant(noms[i][0], noms[i][1], entreprises.get(i % 3), hash));
        }

        LocalDate today = LocalDate.now();
        Session passee1 = session("EXC-0126", excel, sophie, today.minusDays(40), today.minusDays(39), "Paris", "Salle A", 8, StatutSession.TERMINEE);
        Session passee2 = session("AGI-0226", agile, thomas, today.minusDays(25), today.minusDays(24), "Lyon", "Salle B", 8, StatutSession.TERMINEE);
        Session enCours = session("PAR-0326", parole, julie, today, today.plusDays(1), "Paris", "Salle B", 12, StatutSession.EN_COURS);
        Session avenir1 = session("PBI-0426", powerBi, nicolas, today.plusDays(8), today.plusDays(10), "À distance", null, 12, StatutSession.CONFIRMEE);
        Session avenir2 = session("EXC-0526", excel, sophie, today.plusDays(30), today.plusDays(31), "Paris", "Salle A", 14, StatutSession.A_VENIR);

        // Sessions terminées : inscriptions validées + évaluations + présences
        for (int i = 0; i < 6; i++) {
            Session s = i < 3 ? passee1 : passee2;
            Inscription ins = inscription(participants.get(i), s, StatutInscription.VALIDEE, today.minusDays(60 - i));
            boolean reussi = i != 2;
            evaluation(ins, reussi ? new BigDecimal("14.5") : new BigDecimal("8.0"),
                    reussi ? ResultatEvaluation.REUSSITE : ResultatEvaluation.ECHEC);
            presence(ins, true);
        }
        // Session en cours / à venir
        for (int i = 0; i < 5; i++) {
            inscription(participants.get(i), enCours, StatutInscription.VALIDEE, today.minusDays(10 + i));
        }
        for (int i = 2; i < 6; i++) {
            inscription(participants.get(i), avenir1, i < 4 ? StatutInscription.VALIDEE : StatutInscription.EN_ATTENTE, today.minusDays(3));
        }
        inscription(participants.get(6), avenir2, StatutInscription.EN_ATTENTE, today.minusDays(1));

        log.info("[DemoDataSeeder] Données de démonstration créées (mot de passe des comptes : Formagest2026!)");
    }

    // ── helpers ──────────────────────────────────────────────
    private Categorie cat(String nom, String desc, String couleur) {
        return categorieRepository.save(Categorie.builder().nom(nom).description(desc).couleur(couleur).build());
    }

    private Entreprise ent(String nom, String secteur, String ville) {
        return entrepriseRepository.save(Entreprise.builder().nom(nom).secteur(secteur).ville(ville)
                .emailContact("contact@" + nom.toLowerCase().replaceAll("[^a-z]", "") + ".fr").build());
    }

    private Formateur formateur(String prenom, String nom, String login, String specialite, String hash) {
        User u = userRepository.save(User.builder().firstName(prenom).lastName(nom)
                .email(login + "@academieforma.fr").password(hash).role(Role.FORMATEUR).enabled(true).build());
        return formateurRepository.save(Formateur.builder().user(u).specialite(specialite)
                .telephone("01 23 45 67 8" + (login.length() % 10)).disponibilite(Disponibilite.DISPONIBLE).build());
    }

    private Participant participant(String prenom, String nom, Entreprise e, String hash) {
        User u = userRepository.save(User.builder().firstName(prenom).lastName(nom)
                .email((prenom + "." + nom).toLowerCase()
                        .replace("è", "e").replace("é", "e").replace("ï", "i") + "@exemple.fr")
                .password(hash).role(Role.APPRENANT).enabled(true).build());
        return participantRepository.save(Participant.builder().user(u).entreprise(e)
                .telephone("06 12 34 56 78").ville(e.getVille()).statut(StatutParticipant.ACTIF).build());
    }

    private Formation formation(String code, String titre, String desc, Categorie c, NiveauFormation n,
                                int heures, String prix, FormatFormation f, StatutFormation s, Formateur fo) {
        return formationRepository.save(Formation.builder().code(code).titre(titre).description(desc)
                .categorie(c).niveau(n).dureeHeures(heures).prixHt(new BigDecimal(prix))
                .format(f).statut(s).formateur(fo).build());
    }

    private Session session(String code, Formation f, Formateur fo, LocalDate debut, LocalDate fin,
                            String lieu, String salle, int capacite, StatutSession statut) {
        return sessionRepository.save(Session.builder().code(code).formation(f).formateur(fo)
                .dateDebut(debut).dateFin(fin).heureDebut(java.time.LocalTime.of(9, 0))
                .heureFin(java.time.LocalTime.of(17, 0)).lieu(lieu).salle(salle)
                .capaciteMax(capacite).statut(statut).seuilReussite(10).build());
    }

    private Inscription inscription(Participant p, Session s, StatutInscription statut, LocalDate date) {
        return inscriptionRepository.save(Inscription.builder().participant(p).session(s).statut(statut)
                .dateInscription(date.atStartOfDay()).build());
    }

    private void evaluation(Inscription i, BigDecimal note, ResultatEvaluation r) {
        evaluationRepository.save(Evaluation.builder().inscription(i).note(note).resultat(r)
                .dateEvaluation(LocalDateTime.now()).build());
    }

    private void presence(Inscription i, boolean present) {
        presenceRepository.save(Presence.builder().inscription(i).present(present)
                .dateSaisie(LocalDateTime.now()).build());
    }
}
