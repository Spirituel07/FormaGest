package com.formagest.formagest.backend.repository;

import com.formagest.formagest.backend.model.Presence;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface PresenceRepository extends JpaRepository<Presence, Long> {

    Optional<Presence> findByInscriptionId(Long inscriptionId);

    List<Presence> findByInscriptionSessionId(Long sessionId);

    long countByInscriptionSessionIdAndPresentTrue(Long sessionId);

    @Query("SELECT COUNT(p) FROM Presence p WHERE p.inscription.session.id = :sid")
    long countBySessionId(@Param("sid") Long sessionId);
}
