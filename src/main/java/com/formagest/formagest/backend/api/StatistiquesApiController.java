package com.formagest.formagest.backend.api;

import com.formagest.formagest.backend.common.ApiResponse;
import com.formagest.formagest.backend.dto.response.DashboardStatsResponse;
import com.formagest.formagest.backend.dto.response.StatistiquesResponse;
import com.formagest.formagest.backend.service.StatistiquesService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/v1/statistiques")
@RequiredArgsConstructor
public class StatistiquesApiController {

    private final StatistiquesService service;

    // KPIs pour le dashboard (binôme pourra l'appeler)
    @GetMapping("/dashboard")
    public ResponseEntity<ApiResponse<DashboardStatsResponse>> dashboard() {
        return ResponseEntity.ok(ApiResponse.ok(service.getDashboardStats()));
    }

    // Statistiques complètes avec graphiques
    @GetMapping
    public ResponseEntity<ApiResponse<StatistiquesResponse>> statistiques(
            @RequestParam(required = false) Integer annee) {
        return ResponseEntity.ok(ApiResponse.ok(service.getStatistiques(annee)));
    }
}
