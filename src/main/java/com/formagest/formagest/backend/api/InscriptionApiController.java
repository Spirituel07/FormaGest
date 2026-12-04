package com.formagest.formagest.backend.api;

import com.formagest.formagest.backend.common.ApiResponse;
import com.formagest.formagest.backend.common.PageResponse;
import com.formagest.formagest.backend.dto.request.CreateInscriptionRequest;
import com.formagest.formagest.backend.dto.response.InscriptionResponse;
import com.formagest.formagest.backend.model.enums.StatutInscription;
import com.formagest.formagest.backend.service.InscriptionService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/v1/inscriptions")
@RequiredArgsConstructor
public class InscriptionApiController {

    private final InscriptionService service;
    private final com.formagest.formagest.backend.repository.UserRepository userRepository;

    @GetMapping
    public ResponseEntity<ApiResponse<PageResponse<InscriptionResponse>>> filter(
            @RequestParam(defaultValue = "0")  int page,
            @RequestParam(defaultValue = "10") int size,
            @RequestParam(required = false)    StatutInscription statut,
            @RequestParam(required = false)    Long sessionId,
            @RequestParam(required = false)    Long participantId) {
        var pageable = PageRequest.of(page, size, Sort.by("dateInscription").descending());
        return ResponseEntity.ok(ApiResponse.ok(
            service.filter(statut, sessionId, participantId, pageable)));
    }

    @GetMapping("/session/{sessionId}")
    public ResponseEntity<ApiResponse<List<InscriptionResponse>>> findBySession(
            @PathVariable Long sessionId) {
        return ResponseEntity.ok(ApiResponse.ok(service.findBySession(sessionId)));
    }

    @GetMapping("/{id}")
    public ResponseEntity<ApiResponse<InscriptionResponse>> findById(@PathVariable Long id) {
        return ResponseEntity.ok(ApiResponse.ok(service.findById(id)));
    }

    @PostMapping
    @PreAuthorize("hasAnyRole('ADMIN','APPRENANT')")
    public ResponseEntity<ApiResponse<InscriptionResponse>> create(
            @Valid @RequestBody CreateInscriptionRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED)
            .body(ApiResponse.ok("Inscription créée", service.create(request)));
    }

    @PostMapping("/{id}/valider")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<ApiResponse<InscriptionResponse>> valider(
            @PathVariable Long id,
            java.security.Principal principal) {
        // Identifiant de l'admin connecté (le nom du principal est son e-mail)
        Long adminId = userRepository.findByEmail(principal.getName())
            .orElseThrow(() -> new com.formagest.formagest.backend.exception.ResourceNotFoundException("Utilisateur", 0L))
            .getId();
        return ResponseEntity.ok(ApiResponse.ok("Inscription validée", service.valider(id, adminId)));
    }

    @PostMapping("/{id}/annuler")
    @PreAuthorize("hasAnyRole('ADMIN','APPRENANT')")
    public ResponseEntity<ApiResponse<InscriptionResponse>> annuler(
            @PathVariable Long id,
            @RequestParam(required = false) String motif) {
        return ResponseEntity.ok(ApiResponse.ok("Inscription annulée", service.annuler(id, motif)));
    }
}
