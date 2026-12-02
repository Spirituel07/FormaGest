package com.formagest.formagest.backend.repository;

import com.formagest.formagest.backend.model.Inscription;
import com.formagest.formagest.backend.model.enums.StatutInscription;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface InscriptionRepository extends JpaRepository<Inscription, Long> {

    boolean existsByParticipantIdAndSessionId(Long participantId, Long sessionId);

    Page<Inscription> findByStatut(StatutInscription statut, Pageable pageable);

    Page<Inscription> findByParticipantId(Long participantId, Pageable pageable);

    Page<Inscription> findBySessionId(Long sessionId, Pageable pageable);

    List<Inscription> findBySessionIdOrderByDateInscription(Long sessionId);

    long countBySessionIdAndStatut(Long sessionId, StatutInscription statut);

    long countByStatut(StatutInscription statut);

    @Query("""
        SELECT i FROM Inscription i
        WHERE (:statut IS NULL     OR i.statut = :statut)
          AND (:sessionId IS NULL  OR i.session.id = :sessionId)
          AND (:participantId IS NULL OR i.participant.id = :participantId)
        ORDER BY i.dateInscription DESC
        """)
    Page<Inscription> filter(
        @Param("statut")        StatutInscription statut,
        @Param("sessionId")     Long sessionId,
        @Param("participantId") Long participantId,
        Pageable pageable
    );

    // Pour les statistiques M8
    @Query("""
        SELECT MONTH(i.dateInscription) as mois, COUNT(i) as nb
        FROM Inscription i
        WHERE YEAR(i.dateInscription) = :annee AND i.statut = 'VALIDEE'
        GROUP BY MONTH(i.dateInscription)
        ORDER BY MONTH(i.dateInscription)
        """)
    List<Object[]> countValideesByMonth(@Param("annee") int annee);
}
