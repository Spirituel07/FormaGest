package com.formagest.formagest.backend.dto.request;

import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import lombok.*;

import java.math.BigDecimal;

@Data @NoArgsConstructor @AllArgsConstructor
public class EvaluationRequest {

    @DecimalMin(value = "0.0",  message = "Note minimum : 0")
    @DecimalMax(value = "20.0", message = "Note maximum : 20")
    private BigDecimal note;

    private String commentaire;
}
