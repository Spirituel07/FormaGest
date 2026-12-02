package com.formagest.formagest.backend.dto.request;

import jakarta.validation.constraints.NotNull;
import lombok.*;

@Data @NoArgsConstructor @AllArgsConstructor
public class PresenceRequest {

    @NotNull(message = "Le champ présent est obligatoire")
    private Boolean present;

    private String justification;
}