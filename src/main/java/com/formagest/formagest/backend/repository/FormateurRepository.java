package com.formagest.formagest.backend.repository;

import com.formagest.formagest.backend.model.Formateur;
import com.formagest.formagest.backend.model.enums.Disponibilite;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;
import java.util.List;
import java.util.Optional;

@Repository
public interface FormateurRepository extends JpaRepository<Formateur, Long> {
    Optional<Formateur> findByUserId(Long userId);
    Optional<Formateur> findByUserEmail(String email);
    List<Formateur> findByDisponibilite(Disponibilite disponibilite);
    boolean existsByUserId(Long userId);
}
