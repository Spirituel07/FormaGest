package com.formagest.formagest.backend.dto.request;

import jakarta.validation.constraints.NotNull;
import lombok.*;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class CreateInscriptionRequest {

    @NotNull(message = "Le participant est obligatoire")
    private Long participantId;

    @NotNull(message = "La session est obligatoire")
    private Long sessionId;

    private String notes;
}