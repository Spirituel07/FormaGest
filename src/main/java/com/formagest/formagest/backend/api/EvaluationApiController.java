package com.formagest.formagest.backend.api;

import com.formagest.formagest.backend.common.ApiResponse;
import com.formagest.formagest.backend.dto.request.EvaluationRequest;
import com.formagest.formagest.backend.dto.response.EvaluationResponse;
import com.formagest.formagest.backend.service.EvaluationService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/v1/evaluations")
@RequiredArgsConstructor
public class EvaluationApiController {

    private final EvaluationService service;

    @GetMapping("/session/{sessionId}")
    public ResponseEntity<ApiResponse<List<EvaluationResponse>>> findBySession(
            @PathVariable Long sessionId) {
        return ResponseEntity.ok(ApiResponse.ok(service.findBySession(sessionId)));
    }

    @PutMapping("/{inscriptionId}")
    @PreAuthorize("hasAnyRole('ADMIN','FORMATEUR')")
    public ResponseEntity<ApiResponse<EvaluationResponse>> noter(
            @PathVariable Long inscriptionId,
            @Valid @RequestBody EvaluationRequest request) {
        return ResponseEntity.ok(
            ApiResponse.ok("Évaluation enregistrée", service.noter(inscriptionId, request, null)));
    }
}
