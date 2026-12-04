package com.formagest.formagest.backend.repository;

import com.formagest.formagest.backend.model.Inscription;
import com.formagest.formagest.backend.model.Participant;
import com.formagest.formagest.backend.model.Session;
import com.formagest.formagest.backend.model.enums.StatutFormation;
import com.formagest.formagest.backend.model.enums.StatutSession;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.Repository;
import org.springframework.data.repository.query.Param;

import java.time.LocalDate;
import java.util.Collection;
import java.util.List;
import java.util.Optional;

/** Requêtes de l'espace apprenant. */
public interface ApprenantQueryRepository extends Repository<Inscription, Long> {

    @Query("SELECT p FROM Participant p WHERE p.user.email = :email")
    Optional<Participant> findParticipantByEmail(@Param("email") String email);

    @Query("""
        SELECT i FROM Inscription i
        JOIN FETCH i.session s
        JOIN FETCH s.formation
        WHERE i.participant.id = :participantId
        ORDER BY s.dateDebut DESC
        """)
    List<Inscription> findMesInscriptions(@Param("participantId") Long participantId);

    @Query("""
        SELECT s FROM Session s
        JOIN FETCH s.formation f
        WHERE f.statut = :publiee AND s.statut IN :statuts AND s.dateFin >= :today
        ORDER BY s.dateDebut, s.id
        """)
    List<Session> findSessionsOuvertes(@Param("today") LocalDate today,
                                       @Param("statuts") Collection<StatutSession> statuts,
                                       @Param("publiee") StatutFormation publiee);
}
