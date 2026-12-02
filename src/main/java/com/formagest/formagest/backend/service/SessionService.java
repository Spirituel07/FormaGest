package com.formagest.formagest.backend.service;

import com.formagest.formagest.backend.common.PageResponse;
import com.formagest.formagest.backend.dto.response.SessionResponse;
import com.formagest.formagest.backend.model.enums.StatutSession;
import org.springframework.data.domain.Pageable;

import java.util.List;
import java.util.Map;

public interface SessionService {

    // ── Méthodes pour le planning (côté toi) ──────────────────
    PageResponse<SessionResponse> findAll(Pageable pageable);
    SessionResponse findById(Long id);
    List<Map<String, Object>> getCalendarEvents(Integer mois, Integer annee);

    // ── Méthodes CRUD (côté binôme — il complètera l'impl) ────
    // SessionResponse create(CreateSessionRequest request);
    // SessionResponse update(Long id, UpdateSessionRequest request);
    // void delete(Long id);
}
