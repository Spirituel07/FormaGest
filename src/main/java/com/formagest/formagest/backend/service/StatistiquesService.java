package com.formagest.formagest.backend.service;

import com.formagest.formagest.backend.dto.response.DashboardStatsResponse;
import com.formagest.formagest.backend.dto.response.StatistiquesResponse;

public interface StatistiquesService {

    // KPIs pour le widget "À suivre" du tableau de bord
    DashboardStatsResponse getDashboardStats();

    // Page statistiques complète
    StatistiquesResponse getStatistiques(Integer annee);
}