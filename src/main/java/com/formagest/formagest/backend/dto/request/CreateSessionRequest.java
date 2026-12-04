package com.formagest.formagest.backend.dto.request;

import com.formagest.formagest.backend.model.enums.StatutSession;
import jakarta.validation.constraints.*;
import lombok.Data;
import lombok.NoArgsConstructor;
import org.springframework.format.annotation.DateTimeFormat;

import java.time.LocalDate;
import java.time.LocalTime;

@Data
@NoArgsConstructor
public class CreateSessionRequest {

    @NotNull(message = "La formation est obligatoire")
    private Long formationId;

    /** Facultatif : une session peut être créée sans formateur assigné. */
    private Long formateurId;

    @NotNull(message = "La date de début est obligatoire")
    @DateTimeFormat(iso = DateTimeFormat.ISO.DATE)
    private LocalDate dateDebut;

    @NotNull(message = "La date de fin est obligatoire")
    @DateTimeFormat(iso = DateTimeFormat.ISO.DATE)
    private LocalDate dateFin;

    @DateTimeFormat(iso = DateTimeFormat.ISO.TIME)
    private LocalTime heureDebut = LocalTime.of(9, 0);

    @DateTimeFormat(iso = DateTimeFormat.ISO.TIME)
    private LocalTime heureFin = LocalTime.of(17, 0);

    @Size(max = 200, message = "200 caractères maximum")
    private String lieu;

    @Size(max = 100, message = "100 caractères maximum")
    private String salle;

    @NotNull(message = "La capacité est obligatoire")
    @Min(value = 1, message = "La capacité doit être supérieure à 0")
    private Integer capaciteMax = 12;

    private StatutSession statut = StatutSession.A_VENIR;

    @Min(value = 0, message = "Entre 0 et 20")
    @Max(value = 20, message = "Entre 0 et 20")
    private Integer seuilReussite = 10;
}
