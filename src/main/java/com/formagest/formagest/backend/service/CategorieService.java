package com.formagest.formagest.backend.service;

import com.formagest.formagest.backend.dto.response.CategorieResponse;

import java.util.List;

public interface CategorieService {
    List<CategorieResponse> findAll();
}
