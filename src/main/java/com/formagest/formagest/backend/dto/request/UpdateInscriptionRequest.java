package com.formagest.formagest.backend.dto.request;

import com.formagest.formagest.backend.model.enums.StatutInscription;
import jakarta.validation.constraints.NotNull;
import lombok.*;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class UpdateInscriptionRequest {

    @NotNull(message = "Le statut est obligatoire")
    private StatutInscription statut;

    private String notes;
}