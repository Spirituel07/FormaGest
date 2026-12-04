package com.formagest.formagest.backend.dto.response;

import com.formagest.formagest.backend.model.enums.Role;

public record AuthResponse(
        Long   id,
        String email,
        String firstName,
        String lastName,
        Role   role
) {}
