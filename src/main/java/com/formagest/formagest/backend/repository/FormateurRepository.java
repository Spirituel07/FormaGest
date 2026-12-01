package com.formagest.formagest.backend.repository;

import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;
import com.formagest.formagest.backend.model.Formateur;

@Repository
public interface FormateurRepository extends JpaRepository<Formateur, Long> {
    Optional<Formateur> findByUserId(Long userId);
    Optional<Formateur> findByUserEmail(String email);
    List<Formateur> findByDisponibilite(Disponibilite disponibilite);
    boolean existsByUserId(Long userId);
}
