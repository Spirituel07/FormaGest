package com.formagest.formagest.backend.service;

import com.formagest.formagest.backend.dto.request.CreateEntrepriseRequest;
import com.formagest.formagest.backend.dto.response.EntrepriseResponse;

import java.util.List;

public interface EntrepriseService {
    List<EntrepriseResponse> findAll();
    EntrepriseResponse create(CreateEntrepriseRequest request);
}
