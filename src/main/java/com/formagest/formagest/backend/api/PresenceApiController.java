package com.formagest.formagest.backend.api;

import com.formagest.formagest.backend.common.ApiResponse;
import com.formagest.formagest.backend.dto.request.PresenceRequest;
import com.formagest.formagest.backend.dto.response.PresenceResponse;
import com.formagest.formagest.backend.service.PresenceService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/v1/presences")
@RequiredArgsConstructor
public class PresenceApiController {

    private final PresenceService service;

    @GetMapping("/session/{sessionId}")
    public ResponseEntity<ApiResponse<List<PresenceResponse>>> findBySession(
            @PathVariable Long sessionId) {
        return ResponseEntity.ok(ApiResponse.ok(service.findBySession(sessionId)));
    }

    @PutMapping("/{inscriptionId}")
    @PreAuthorize("hasAnyRole('ADMIN','FORMATEUR')")
    public ResponseEntity<ApiResponse<PresenceResponse>> enregistrer(
            @PathVariable Long inscriptionId,
            @Valid @RequestBody PresenceRequest request) {
        return ResponseEntity.ok(
            ApiResponse.ok("Présence enregistrée", service.enregistrer(inscriptionId, request, null)));
    }

    // Sauvegarde toutes les présences d'une session en une seule requête
    @PostMapping("/session/{sessionId}/batch")
    @PreAuthorize("hasAnyRole('ADMIN','FORMATEUR')")
    public ResponseEntity<ApiResponse<Void>> enregistrerBatch(
            @PathVariable Long sessionId,
            @RequestBody Map<Long, Boolean> presences) {
        service.enregistrerBatch(sessionId, presences, null);
        return ResponseEntity.ok(ApiResponse.ok("Présences enregistrées", null));
    }
}