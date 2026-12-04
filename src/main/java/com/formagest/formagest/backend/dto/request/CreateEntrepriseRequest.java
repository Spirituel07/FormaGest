package com.formagest.formagest.backend.dto.request;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
public class CreateEntrepriseRequest {

    @NotBlank(message = "Le nom est obligatoire")
    @Size(max = 100, message = "100 caractères maximum")
    private String nom;

    @Size(max = 100, message = "100 caractères maximum")
    private String secteur;

    @Size(max = 100, message = "100 caractères maximum")
    private String ville;
}
