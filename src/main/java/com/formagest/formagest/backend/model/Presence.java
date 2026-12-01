package com.formagest.formagest.backend.model;

import jakarta.persistence.*;
import lombok.*;
import org.springframework.data.annotation.CreatedDate;
import org.springframework.data.jpa.domain.support.AuditingEntityListener;
import java.time.LocalDateTime;
@Entity
@Table(name = "presences")
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@EntityListeners(AuditingEntityListener.class)
public class Presence {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @OneToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "inscription_id", nullable = false, unique = true)
    private Inscription inscription;

    @Column(nullable = false)
    @Builder.Default
    private boolean present = false;

    @Column(name = "date_saisie")
    private LocalDateTime dateSaisie;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "saisie_par")
    private User saisiePar;

    @Column(columnDefinition = "TEXT")
    private String justification;

    @CreatedDate
    @Column(name = "created_at", nullable = false, updatable = false)
    private LocalDateTime createdAt;
}