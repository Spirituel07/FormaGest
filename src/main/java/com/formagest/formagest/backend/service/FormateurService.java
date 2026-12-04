package com.formagest.formagest.backend.service;

import com.formagest.formagest.backend.dto.request.CreateFormateurRequest;
import com.formagest.formagest.backend.dto.request.UpdateFormateurRequest;
import com.formagest.formagest.backend.dto.response.FormateurDetailResponse;
import com.formagest.formagest.backend.dto.response.FormateurResponse;
import com.formagest.formagest.backend.model.enums.Disponibilite;

import java.util.List;

public interface FormateurService {

    List<FormateurResponse> search(String search, String specialite, Disponibilite disponibilite);

    List<String> specialites();

    FormateurResponse findById(Long id);

    FormateurDetailResponse detail(Long id);

    FormateurResponse create(CreateFormateurRequest request);

    FormateurResponse update(Long id, UpdateFormateurRequest request);

    void delete(Long id);
}
