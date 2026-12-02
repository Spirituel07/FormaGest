package com.formagest.formagest.backend.service;

import com.formagest.formagest.backend.dto.request.LoginRequest;
import com.formagest.formagest.backend.dto.response.AuthResponse;
import jakarta.servlet.http.HttpServletResponse;

public interface AuthService {

    AuthResponse login(LoginRequest request, HttpServletResponse response);

    void logout(HttpServletResponse response);
}