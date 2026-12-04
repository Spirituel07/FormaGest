package com.formagest.formagest.backend.repository;

import com.formagest.formagest.backend.model.*;
import com.formagest.formagest.backend.model.enums.*;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.Repository;
import org.springframework.data.repository.query.Param;

import java.time.LocalDate;
import java.util.Collection;
import java.util.List;

/**
 * Requêtes de recherche et d'agrégation des modules Formations / Sessions / Formateurs /
 * Participants / Tableau de bord.
 *
 * Regroupées ici pour ne pas modifier les repositories existants (moins de conflits Git).
 * Conventions : les paramètres ne sont JAMAIS null (search = "%" si vide, id = 0 si « pas de filtre »,
 * listes d'énumérations complètes si « pas de filtre ») afin d'éviter les problèmes de typage des
 * paramètres nuls avec PostgreSQL.
 */
public interface GestionQueryRepository extends Repository<Inscription, Long> {

    // ═══════════════ FORMATIONS ═══════════════

    @Query("""
        SELECT f FROM Formation f
        WHERE (LOWER(f.titre) LIKE :search OR LOWER(f.code) LIKE :search)
          AND (:categorieId = 0L OR f.categorie.id = :categorieId)
          AND (:formateurId = 0L OR f.formateur.id = :formateurId)
          AND f.statut IN :statuts
        """)
    Page<Formation> searchFormations(@Param("search") String search,
                                     @Param("categorieId") long categorieId,
                                     @Param("formateurId") long formateurId,
                                     @Param("statuts") Collection<StatutFormation> statuts,
                                     Pageable pageable);

    @Query("SELECT COUNT(s) FROM Session s WHERE s.formation.id = :formationId")
    long countSessionsByFormation(@Param("formationId") Long formationId);

    @Query("SELECT s FROM Session s WHERE s.formation.id = :formationId ORDER BY s.dateDebut DESC")
    List<Session> findSessionsByFormation(@Param("formationId") Long formationId, Pageable pageable);

    // ═══════════════ SESSIONS ═══════════════

    @Query("""
        SELECT s FROM Session s
        WHERE s.dateDebut <= :fin AND s.dateFin >= :debut
          AND (LOWER(s.formation.titre) LIKE :search OR LOWER(s.code) LIKE :search)
          AND (:lieu = '' OR s.lieu = :lieu)
          AND s.statut IN :statuts
        """)
    Page<Session> searchSessions(@Param("search") String search,
                                 @Param("debut") LocalDate debut,
                                 @Param("fin") LocalDate fin,
                                 @Param("lieu") String lieu,
                                 @Param("statuts") Collection<StatutSession> statuts,
                                 Pageable pageable);

    @Query("SELECT s FROM Session s WHERE s.dateDebut <= :fin AND s.dateFin >= :debut")
    List<Session> findSessionsInPeriod(@Param("debut") LocalDate debut, @Param("fin") LocalDate fin);

    @Query("""
        SELECT COUNT(s) FROM Session s
        WHERE s.dateDebut <= :fin AND s.dateFin >= :debut AND s.statut IN :statuts
        """)
    long countSessionsInPeriod(@Param("debut") LocalDate debut, @Param("fin") LocalDate fin,
                               @Param("statuts") Collection<StatutSession> statuts);

    /** [sessionId, nbInscritsValidés] pour les sessions de la période. */
    @Query("""
        SELECT i.session.id, COUNT(i) FROM Inscription i
        WHERE i.statut = :statut AND i.session.dateDebut <= :fin AND i.session.dateFin >= :debut
        GROUP BY i.session.id
        """)
    List<Object[]> countValidatedBySessionInPeriod(@Param("debut") LocalDate debut, @Param("fin") LocalDate fin,
                                                   @Param("statut") StatutInscription statut);

    @Query("SELECT DISTINCT s.lieu FROM Session s WHERE s.lieu IS NOT NULL AND s.lieu <> '' ORDER BY s.lieu")
    List<String> findLieux();

    @Query("""
        SELECT COUNT(s) FROM Session s
        WHERE s.formateur.id = :formateurId AND s.statut NOT IN :exclus
          AND s.dateDebut <= :fin AND s.dateFin >= :debut AND s.id <> :excludeId
        """)
    long countOverlaps(@Param("formateurId") Long formateurId,
                       @Param("debut") LocalDate debut, @Param("fin") LocalDate fin,
                       @Param("exclus") Collection<StatutSession> exclus,
                       @Param("excludeId") Long excludeId);

    @Query("SELECT COUNT(i) FROM Inscription i WHERE i.session.id = :sessionId")
    long countInscriptionsBySession(@Param("sessionId") Long sessionId);

    @Query("""
        SELECT s FROM Session s
        WHERE s.dateFin >= :today AND s.statut IN :statuts
        ORDER BY s.dateDebut, s.id
        """)
    List<Session> findUpcomingSessions(@Param("today") LocalDate today,
                                       @Param("statuts") Collection<StatutSession> statuts,
                                       Pageable pageable);

    // ═══════════════ FORMATEURS ═══════════════

    @Query("""
        SELECT f FROM Formateur f
        WHERE (LOWER(CONCAT(f.user.firstName, ' ', f.user.lastName)) LIKE :search
               OR LOWER(f.user.email) LIKE :search
               OR LOWER(COALESCE(f.specialite, '')) LIKE :search)
          AND (:specialite = '' OR f.specialite = :specialite)
          AND f.disponibilite IN :disponibilites
        ORDER BY f.user.lastName, f.user.firstName, f.id
        """)
    List<Formateur> searchFormateurs(@Param("search") String search,
                                     @Param("specialite") String specialite,
                                     @Param("disponibilites") Collection<Disponibilite> disponibilites);

    @Query("""
        SELECT DISTINCT f.specialite FROM Formateur f
        WHERE f.specialite IS NOT NULL AND f.specialite <> '' ORDER BY f.specialite
        """)
    List<String> findSpecialites();

    @Query("SELECT COUNT(f) FROM Formation f WHERE f.formateur.id = :formateurId")
    long countFormationsByFormateur(@Param("formateurId") Long formateurId);

    @Query("""
        SELECT s FROM Session s
        WHERE s.formateur.id = :formateurId AND s.dateFin >= :today AND s.statut IN :statuts
        ORDER BY s.dateDebut
        """)
    List<Session> findNextSessionsOfFormateur(@Param("formateurId") Long formateurId,
                                              @Param("today") LocalDate today,
                                              @Param("statuts") Collection<StatutSession> statuts,
                                              Pageable pageable);

    @Query("SELECT s FROM Session s WHERE s.formateur.id = :formateurId ORDER BY s.dateDebut DESC")
    List<Session> findSessionsOfFormateur(@Param("formateurId") Long formateurId, Pageable pageable);

    @Modifying
    @Query("UPDATE Formation f SET f.formateur = NULL WHERE f.formateur.id = :formateurId")
    int detachFormateurFromFormations(@Param("formateurId") Long formateurId);

    @Modifying
    @Query("UPDATE Session s SET s.formateur = NULL WHERE s.formateur.id = :formateurId")
    int detachFormateurFromSessions(@Param("formateurId") Long formateurId);

    // ═══════════════ PARTICIPANTS ═══════════════

    @Query("""
        SELECT p FROM Participant p
        WHERE (LOWER(CONCAT(p.user.firstName, ' ', p.user.lastName)) LIKE :search
               OR LOWER(p.user.email) LIKE :search)
          AND (:entrepriseId = 0L OR p.entreprise.id = :entrepriseId)
          AND p.statut IN :statuts
        ORDER BY p.id DESC
        """)
    Page<Participant> searchParticipants(@Param("search") String search,
                                         @Param("entrepriseId") long entrepriseId,
                                         @Param("statuts") Collection<StatutParticipant> statuts,
                                         Pageable pageable);

    @Query("SELECT COUNT(i) FROM Inscription i WHERE i.participant.id = :participantId AND i.statut = :statut")
    long countInscriptionsByParticipant(@Param("participantId") Long participantId,
                                        @Param("statut") StatutInscription statut);

    @Query("SELECT COUNT(i) FROM Inscription i WHERE i.participant.id = :participantId")
    long countAllInscriptionsByParticipant(@Param("participantId") Long participantId);

    @Query("""
        SELECT i FROM Inscription i
        JOIN FETCH i.session s
        JOIN FETCH s.formation
        WHERE i.participant.id = :participantId AND i.statut <> :exclu
        ORDER BY s.dateDebut DESC
        """)
    List<Inscription> findHistoriqueParticipant(@Param("participantId") Long participantId,
                                                @Param("exclu") StatutInscription exclu,
                                                Pageable pageable);

    // ═══════════════ TABLEAU DE BORD ═══════════════

    @Query("""
        SELECT COUNT(DISTINCT s.formation.id) FROM Session s
        WHERE s.statut <> :annulee AND s.dateDebut <= :fin AND s.dateFin >= :debut
        """)
    long countActiveFormations(@Param("debut") LocalDate debut, @Param("fin") LocalDate fin,
                               @Param("annulee") StatutSession annulee);

    @Query("""
        SELECT COUNT(DISTINCT i.participant.id) FROM Inscription i
        WHERE i.statut = :statut AND i.session.dateDebut BETWEEN :debut AND :fin
        """)
    long countDistinctParticipantsInscrits(@Param("debut") LocalDate debut, @Param("fin") LocalDate fin,
                                           @Param("statut") StatutInscription statut);

    @Query("""
        SELECT COALESCE(SUM(s.capaciteMax), 0L) FROM Session s
        WHERE s.statut <> :annulee AND s.dateDebut BETWEEN :debut AND :fin
        """)
    long sumCapacite(@Param("debut") LocalDate debut, @Param("fin") LocalDate fin,
                     @Param("annulee") StatutSession annulee);

    @Query("""
        SELECT COUNT(i) FROM Inscription i
        WHERE i.statut = :statut AND i.session.statut <> :annulee
          AND i.session.dateDebut BETWEEN :debut AND :fin
        """)
    long countValidatedInscriptions(@Param("debut") LocalDate debut, @Param("fin") LocalDate fin,
                                    @Param("statut") StatutInscription statut,
                                    @Param("annulee") StatutSession annulee);

    @Query("""
        SELECT COUNT(e) FROM Evaluation e
        WHERE e.resultat = :resultat AND e.inscription.session.dateDebut BETWEEN :debut AND :fin
        """)
    long countEvaluations(@Param("debut") LocalDate debut, @Param("fin") LocalDate fin,
                          @Param("resultat") ResultatEvaluation resultat);

    @Query("""
        SELECT COUNT(s) FROM Session s
        WHERE s.statut IN :statuts AND s.dateDebut BETWEEN :debut AND :fin
        """)
    long countSessionsStartingBetween(@Param("debut") LocalDate debut, @Param("fin") LocalDate fin,
                                      @Param("statuts") Collection<StatutSession> statuts);

    @Query("SELECT DISTINCT YEAR(s.dateDebut) FROM Session s")
    List<Integer> findSessionYears();

    /** Inscriptions validées, présentes, réussies, d'une session terminée récemment, dont l'attestation n'est pas envoyée. */
    @Query("""
        SELECT COUNT(i) FROM Inscription i
        WHERE i.statut = :valide AND i.session.statut = :terminee AND i.session.dateFin >= :depuis
          AND EXISTS (SELECT 1 FROM Presence p WHERE p.inscription = i AND p.present = true)
          AND EXISTS (SELECT 1 FROM Evaluation ev WHERE ev.inscription = i AND ev.resultat = :reussite)
          AND NOT EXISTS (SELECT 1 FROM Attestation a WHERE a.inscription = i AND a.dateEnvoi IS NOT NULL)
        """)
    long countAttestationsAEnvoyer(@Param("depuis") LocalDate depuis,
                                   @Param("valide") StatutInscription valide,
                                   @Param("terminee") StatutSession terminee,
                                   @Param("reussite") ResultatEvaluation reussite);

    @Query("""
        SELECT s FROM Session s
        WHERE s.statut = :terminee AND s.dateFin >= :depuis
          AND EXISTS (
              SELECT 1 FROM Inscription i
              WHERE i.session = s AND i.statut = :valide
                AND EXISTS (SELECT 1 FROM Presence p WHERE p.inscription = i AND p.present = true)
                AND EXISTS (SELECT 1 FROM Evaluation ev WHERE ev.inscription = i AND ev.resultat = :reussite)
                AND NOT EXISTS (SELECT 1 FROM Attestation a WHERE a.inscription = i AND a.dateEnvoi IS NOT NULL))
        ORDER BY s.dateFin DESC
        """)
    List<Session> findLatestSessionWithPendingAttestations(@Param("depuis") LocalDate depuis,
                                                          @Param("valide") StatutInscription valide,
                                                          @Param("terminee") StatutSession terminee,
                                                          @Param("reussite") ResultatEvaluation reussite,
                                                          Pageable pageable);
}
