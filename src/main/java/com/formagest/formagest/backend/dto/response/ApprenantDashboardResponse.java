package com.formagest.formagest.backend.dto.response;

import java.util.List;

public record ApprenantDashboardResponse(
        String prenom,
        long inscriptionsValidees,
        long inscriptionsEnAttente,
        long formationsTerminees,
        long reussites,
        List<MonInscriptionResponse> prochaines
) {}
