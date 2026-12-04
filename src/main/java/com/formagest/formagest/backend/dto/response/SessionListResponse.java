package com.formagest.formagest.backend.dto.response;

import com.formagest.formagest.backend.common.PageResponse;

/** Page de sessions + indicateurs de la période (mois) + compteurs des onglets. */
public record SessionListResponse(
        PageResponse<SessionResponse> page,
        Stats stats,
        Tabs tabs
) {
    public record Stats(long sessions, long participantsInscrits, long placesDisponibles) {}

    public record Tabs(long toutes, long enCours, long aVenir, long terminees) {}
}
