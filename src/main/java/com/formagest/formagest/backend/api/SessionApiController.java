package com.formagest.formagest.backend.api;

import com.formagest.formagest.backend.common.ApiResponse;
import com.formagest.formagest.backend.service.SessionService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/v1/sessions")
@RequiredArgsConstructor
public class SessionApiController {

    private final SessionService sessionService;

    // Endpoint appelé par FullCalendar.js pour charger les événements
    @GetMapping("/calendar")
    public ResponseEntity<List<Map<String, Object>>> calendar(
            @RequestParam(required = false) Integer mois,
            @RequestParam(required = false) Integer annee) {
        return ResponseEntity.ok(sessionService.getCalendarEvents(mois, annee));
    }

    @GetMapping("/{id}")
    public ResponseEntity<ApiResponse<Object>> findById(@PathVariable Long id) {
        return ResponseEntity.ok(ApiResponse.ok(sessionService.findById(id)));
    }
}