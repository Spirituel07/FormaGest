package com.formagest.formagest.backend.service;

import com.formagest.formagest.backend.dto.request.EvaluationRequest;
import com.formagest.formagest.backend.dto.response.EvaluationResponse;

import java.util.List;

public interface EvaluationService {

    List<EvaluationResponse> findBySession(Long sessionId);

    EvaluationResponse noter(Long inscriptionId, EvaluationRequest request, Long formateurId);
}