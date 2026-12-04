package com.formagest.formagest.backend.repository;

import com.formagest.formagest.backend.model.Entreprise;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;
import java.util.Optional;

@Repository
public interface EntrepriseRepository extends JpaRepository<Entreprise, Long> {
    Optional<Entreprise> findByNomIgnoreCase(String nom);
    boolean existsByNomIgnoreCase(String nom);
    java.util.List<Entreprise> findAllByOrderByNomAsc();
}
