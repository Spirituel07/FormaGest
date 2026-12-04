package com.formagest.formagest.backend.dto.response;

import java.util.List;

/** Données de la page « Tableau de bord ». Les valeurs null signifient « pas de données ». */
public record DashboardResponse(
        int year,
        List<Integer> years,
        String moisCourant,
        String moisPrecedent,
        Kpis kpis,
        Chart chart,
        Todo todo,
        List<SessionResponse> prochainesSessions
) {
    public record Kpi(Long value, Long delta) {}

    public record Kpis(Kpi formationsEnCours, long inscrits, Kpi tauxRemplissage, Kpi tauxReussite) {}

    public record ChartMonth(int month, String label, long current, long previous,
                             int currentPct, int previousPct) {}

    public record Chart(int year, int previousYear, List<ChartMonth> months) {}

    public record Todo(long inscriptionsAValider, long sessionsAPreparer,
                       long attestationsAEnvoyer, String attestationsSousTitre) {}
}
