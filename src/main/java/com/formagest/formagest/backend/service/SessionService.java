package com.formagest.formagest.backend.service;

import com.formagest.formagest.backend.common.PageResponse;
import com.formagest.formagest.backend.dto.request.CreateSessionRequest;
import com.formagest.formagest.backend.dto.request.UpdateSessionRequest;
import com.formagest.formagest.backend.dto.response.SessionListResponse;
import com.formagest.formagest.backend.dto.response.SessionResponse;
import com.formagest.formagest.backend.model.enums.StatutSession;
import org.springframework.data.domain.Pageable;

import java.util.List;
import java.util.Map;

public interface SessionService {

    // ── Planning (déjà en place) ──────────────────────────────
    PageResponse<SessionResponse> findAll(Pageable pageable);
    SessionResponse findById(Long id);
    List<Map<String, Object>> getCalendarEvents(Integer mois, Integer annee);

    // ── Gestion des sessions (CRUD) ───────────────────────────
    /**
     * @param mois   "AAAA-MM" (sessions chevauchant le mois) ou vide
     * @param onglet "en-cours" | "a-venir" | "terminees" ou vide
     */
    SessionListResponse search(String search, String mois, String lieu, StatutSession statut,
                               String onglet, Pageable pageable);

    List<String> lieux();

    /** Prochaines sessions (ni terminées ni annulées), pour le tableau de bord. */
    List<SessionResponse> upcoming(int limit);

    SessionResponse create(CreateSessionRequest request);

    SessionResponse update(Long id, UpdateSessionRequest request);

    SessionResponse updateStatut(Long id, StatutSession statut);

    void delete(Long id);
}
