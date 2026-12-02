package com.formagest.formagest.backend.service;

import com.formagest.formagest.backend.dto.request.PresenceRequest;
import com.formagest.formagest.backend.dto.response.PresenceResponse;

import java.util.List;

public interface PresenceService {

    List<PresenceResponse> findBySession(Long sessionId);

    PresenceResponse enregistrer(Long inscriptionId, PresenceRequest request, Long formateurId);

    void enregistrerBatch(Long sessionId, java.util.Map<Long, Boolean> presences, Long formateurId);
}
