package com.formagest.formagest.backend.model;

import jakarta.persistence.*;
import lombok.*;
import org.springframework.data.annotation.CreatedDate;
import org.springframework.data.annotation.LastModifiedDate;
import org.springframework.data.jpa.domain.support.AuditingEntityListener;
import java.time.LocalDateTime;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.ArrayList;
import java.util.List;
import com.fasterxml.jackson.annotation.JsonIgnore;
import com.formagest.formagest.backend.model.enums.StatutSession;
@Entity
@Table(name = "sessions", indexes = {
    @Index(name = "idx_sessions_formation", columnList = "formation_id"),
    @Index(name = "idx_sessions_formateur", columnList = "formateur_id"),
    @Index(name = "idx_sessions_dates",     columnList = "date_debut,date_fin"),
    @Index(name = "idx_sessions_statut",    columnList = "statut")
})
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@EntityListeners(AuditingEntityListener.class)
public class Session {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, unique = true, length = 20)
    private String code;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "formation_id", nullable = false)
    private Formation formation;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "formateur_id")
    private Formateur formateur;

    @Column(name = "date_debut", nullable = false)
    private LocalDate dateDebut;

    @Column(name = "date_fin", nullable = false)
    private LocalDate dateFin;

    @Column(name = "heure_debut", nullable = false)
    @Builder.Default
    private LocalTime heureDebut = LocalTime.of(9, 0);

    @Column(name = "heure_fin", nullable = false)
    @Builder.Default
    private LocalTime heureFin = LocalTime.of(17, 0);

    @Column(length = 200)
    private String lieu;

    @Column(length = 100)
    private String salle;

    @Column(name = "capacite_max", nullable = false)
    private Integer capaciteMax;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    @Builder.Default
    private StatutSession statut = StatutSession.A_VENIR;

    @Column(name = "seuil_reussite", nullable = false)
    @Builder.Default
    private Integer seuilReussite = 10;

    @OneToMany(mappedBy = "session", fetch = FetchType.LAZY)
    @JsonIgnore
    @Builder.Default
    private List<Inscription> inscriptions = new ArrayList<>();

    @CreatedDate
    @Column(name = "created_at", nullable = false, updatable = false)
    private LocalDateTime createdAt;

    @LastModifiedDate
    @Column(name = "updated_at")
    private LocalDateTime updatedAt;
}