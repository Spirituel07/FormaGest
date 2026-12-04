package com.formagest.formagest.backend.dto.request;

import com.formagest.formagest.backend.model.enums.FormatFormation;
import com.formagest.formagest.backend.model.enums.NiveauFormation;
import com.formagest.formagest.backend.model.enums.StatutFormation;
import jakarta.validation.constraints.*;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;

@Data
@NoArgsConstructor
public class CreateFormationRequest {

    @NotBlank(message = "Le titre est obligatoire")
    @Size(max = 200, message = "200 caractères maximum")
    private String titre;

    @NotBlank(message = "La description est obligatoire")
    private String description;

    @NotNull(message = "La catégorie est obligatoire")
    private Long categorieId;

    private NiveauFormation niveau;

    @NotNull(message = "La durée est obligatoire")
    @Min(value = 1, message = "La durée doit être supérieure à 0")
    @Max(value = 999, message = "999 heures maximum")
    private Integer dureeHeures;

    @NotNull(message = "Le prix est obligatoire")
    @DecimalMin(value = "0.0", message = "Le prix doit être positif ou nul")
    private BigDecimal prixHt;

    @NotNull(message = "Le format est obligatoire")
    private FormatFormation format = FormatFormation.PRESENTIEL;

    @NotNull(message = "Le formateur référent est obligatoire")
    private Long formateurId;

    private StatutFormation statut = StatutFormation.BROUILLON;
}
