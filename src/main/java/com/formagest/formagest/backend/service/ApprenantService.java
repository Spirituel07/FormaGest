package com.formagest.formagest.backend.service;

import com.formagest.formagest.backend.dto.response.ApprenantDashboardResponse;
import com.formagest.formagest.backend.dto.response.MonInscriptionResponse;
import com.formagest.formagest.backend.dto.response.SessionOuverteResponse;

import java.util.List;

/** Espace apprenant : toutes les méthodes agissent sur le compte connecté (identifié par son e-mail). */
public interface ApprenantService {

    ApprenantDashboardResponse dashboard(String email);

    List<MonInscriptionResponse> mesInscriptions(String email);

    List<SessionOuverteResponse> catalogue(String email);

    void sinscrire(String email, Long sessionId, String notes);

    void annuler(String email, Long inscriptionId, String motif);
}
