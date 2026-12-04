package com.formagest.formagest.backend.repository;

import com.formagest.formagest.backend.model.Formation;
import com.formagest.formagest.backend.model.enums.StatutFormation;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;
import java.util.Optional;

@Repository
public interface FormationRepository extends JpaRepository<Formation, Long> {
    Optional<Formation> findByCode(String code);
    boolean existsByCode(String code);
    Page<Formation> findByTitreContainingIgnoreCase(String titre, Pageable pageable);
    Page<Formation> findByStatut(StatutFormation statut, Pageable pageable);
    Page<Formation> findByCategorieId(Long categorieId, Pageable pageable);
    Page<Formation> findByFormateurId(Long formateurId, Pageable pageable);
    long countByStatut(com.formagest.formagest.backend.model.enums.StatutFormation statut);
}
