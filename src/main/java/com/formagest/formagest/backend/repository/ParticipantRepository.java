package com.formagest.formagest.backend.repository;

import com.formagest.formagest.backend.model.Participant;
import com.formagest.formagest.backend.model.enums.StatutParticipant;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;
import java.util.Optional;

@Repository
public interface ParticipantRepository extends JpaRepository<Participant, Long> {
    Optional<Participant> findByUserId(Long userId);
    Optional<Participant> findByUserEmail(String email);
    boolean existsByUserId(Long userId);
    Page<Participant> findByStatut(StatutParticipant statut, Pageable pageable);
    Page<Participant> findByEntrepriseId(Long entrepriseId, Pageable pageable);
}
