package com.formagest.formagest.backend.repository;

import com.formagest.formagest.backend.model.Evaluation;
import com.formagest.formagest.backend.model.enums.ResultatEvaluation;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface EvaluationRepository extends JpaRepository<Evaluation, Long> {

    Optional<Evaluation> findByInscriptionId(Long inscriptionId);

    List<Evaluation> findByInscriptionSessionId(Long sessionId);

    long countByInscriptionSessionIdAndResultat(Long sessionId, ResultatEvaluation resultat);

    @Query("SELECT AVG(e.note) FROM Evaluation e WHERE e.inscription.session.id = :sid AND e.note IS NOT NULL")
    Optional<Double> findAverageNoteBySessionId(@Param("sid") Long sessionId);

    @Query("SELECT AVG(e.note) FROM Evaluation e WHERE e.note IS NOT NULL")
    Optional<Double> findGlobalAverageNote();
}
