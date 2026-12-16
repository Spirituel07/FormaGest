package com.formagest.formagest.backend.repository;

import com.formagest.formagest.backend.model.Session;
import com.formagest.formagest.backend.model.enums.StatutSession;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

@Repository
public interface SessionRepository extends JpaRepository<Session, Long> {

    boolean existsByCode(String code);
    Optional<Session> findByCode(String code);

    Page<Session> findByStatut(StatutSession statut, Pageable pageable);
    Page<Session> findByFormationId(Long formationId, Pageable pageable);
    Page<Session> findByFormateurId(Long formateurId, Pageable pageable);

    @Query("SELECT s FROM Session s WHERE s.dateDebut <= :fin AND s.dateFin >= :debut ORDER BY s.dateDebut, s.id")
    List<Session> findCalendarSessions(@Param("debut") LocalDate debut, @Param("fin") LocalDate fin);

    @Query("""
        SELECT s FROM Session s
        WHERE (:statut IS NULL OR s.statut = :statut)
          AND (:formateurId IS NULL OR s.formateur.id = :formateurId)
          AND (:mois IS NULL OR MONTH(s.dateDebut) = :mois)
          AND (:annee IS NULL OR YEAR(s.dateDebut) = :annee)
        """)
    Page<Session> filter(
        @Param("statut")      StatutSession statut,
        @Param("formateurId") Long formateurId,
        @Param("mois")        Integer mois,
        @Param("annee")       Integer annee,
        Pageable pageable
    );

    @Query("SELECT COUNT(i) FROM Inscription i WHERE i.session.id = :sid AND i.statut = 'VALIDEE'")
    long countInscritsValides(@Param("sid") Long sessionId);

    @Query("SELECT COUNT(i), s.capaciteMax FROM Session s LEFT JOIN s.inscriptions i WHERE i.statut = 'VALIDEE' GROUP BY s.id, s.capaciteMax")
    List<Object[]> findAllSessionsWithCapacity();
}