package com.formagest.formagest.backend.service;

import com.formagest.formagest.backend.dto.response.DashboardResponse;

public interface DashboardService {

    /** @param year année affichée ; null = année courante. */
    DashboardResponse build(Integer year);
}
