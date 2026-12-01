package com.formagest.formagest.backend.model;

import com.formagest.formagest.backend.model.enums.FormatFormation;
import com.formagest.formagest.backend.model.enums.NiveauFormation;
import com.formagest.formagest.backend.model.enums.StatutFormation;
import jakarta.persistence.*;
import lombok.*;
import org.springframework.data.annotation.CreatedDate;
import org.springframework.data.annotation.LastModifiedDate;
import org.springframework.data.jpa.domain.support.AuditingEntityListener;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Entity
@Table(
    name = "formations",
    indexes = {
        @Index(name = "idx_formations_categorie", columnList = "categorie_id"),
        @Index(name = "idx_formations_formateur", columnList = "formateur_id"),
        @Index(name = "idx_formations_statut",    columnList = "statut")
    }
)
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@EntityListeners(AuditingEntityListener.class)
public class Formation {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, unique = true, length = 20)
    private String code;

    @Column(nullable = false, length = 200)
    private String titre;

    @Column(columnDefinition = "TEXT")
    private String description;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "categorie_id")
    private Categorie categorie;

    @Enumerated(EnumType.STRING)
    @Column(length = 30)
    private NiveauFormation niveau;

    @Column(name = "duree_heures", nullable = false)
    private Integer dureeHeures;

    @Column(name = "prix_ht", nullable = false, precision = 10, scale = 2)
    private BigDecimal prixHt;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    @Builder.Default
    private FormatFormation format = FormatFormation.PRESENTIEL;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    @Builder.Default
    private StatutFormation statut = StatutFormation.BROUILLON;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "formateur_id")
    private Formateur formateur;

    @CreatedDate
    @Column(name = "created_at", nullable = false, updatable = false)
    private LocalDateTime createdAt;

    @LastModifiedDate
    @Column(name = "updated_at")
    private LocalDateTime updatedAt;
}