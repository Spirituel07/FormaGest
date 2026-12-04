package com.formagest.formagest.backend.serviceimpl;

import com.formagest.formagest.backend.dto.request.LoginRequest;
import com.formagest.formagest.backend.dto.response.AuthResponse;
import com.formagest.formagest.backend.exception.ForbiddenException;
import com.formagest.formagest.backend.model.User;
import com.formagest.formagest.backend.model.enums.Role;
import com.formagest.formagest.backend.repository.UserRepository;
import com.formagest.formagest.backend.security.JwtCookieFilter;
import com.formagest.formagest.backend.security.JwtUtil;
import com.formagest.formagest.backend.service.AuthService;
import jakarta.servlet.http.HttpServletResponse;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpHeaders;
import org.springframework.http.ResponseCookie;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.stereotype.Service;

import java.time.Duration;

/**
 * Connexion / déconnexion.
 * Le JWT est posé dans un cookie HTTP-only, SameSite=Strict (lu par JwtCookieFilter).
 */
@Service
@RequiredArgsConstructor
public class AuthServiceImpl implements AuthService {

    private final AuthenticationManager authenticationManager;
    private final UserRepository        userRepository;
    private final JwtUtil               jwtUtil;

    /** Mettre app.cookie.secure=true derrière HTTPS (production). */
    @Value("${app.cookie.secure:false}")
    private boolean secureCookie;

    @Override
    public AuthResponse login(LoginRequest request, HttpServletResponse response) {
        String email = request.getEmail().trim().toLowerCase();

        // Lève BadCredentialsException / DisabledException si e-mail, mot de passe ou compte invalide
        Authentication auth = authenticationManager.authenticate(
                new UsernamePasswordAuthenticationToken(email, request.getPassword()));

        User user = userRepository.findByEmail(email)
                .orElseThrow(() -> new BadCredentialsException("Identifiants invalides"));

        // Même message qu'un mauvais mot de passe : on ne révèle pas le profil réel du compte
        if (request.getRole() != null && user.getRole() != request.getRole()) {
            throw new BadCredentialsException("Identifiants invalides");
        }

        String token = jwtUtil.generateToken((UserDetails) auth.getPrincipal());
        ResponseCookie cookie = ResponseCookie.from(JwtCookieFilter.COOKIE_NAME, token)
                .httpOnly(true)
                .secure(secureCookie)
                .sameSite("Strict")
                .path("/")
                .maxAge(Duration.ofMillis(jwtUtil.getExpiration()))
                .build();
        response.addHeader(HttpHeaders.SET_COOKIE, cookie.toString());

        return new AuthResponse(user.getId(), user.getEmail(), user.getFirstName(),
                user.getLastName(), user.getRole());
    }

    @Override
    public void logout(HttpServletResponse response) {
        ResponseCookie expired = ResponseCookie.from(JwtCookieFilter.COOKIE_NAME, "")
                .httpOnly(true)
                .secure(secureCookie)
                .sameSite("Strict")
                .path("/")
                .maxAge(Duration.ZERO)
                .build();
        response.addHeader(HttpHeaders.SET_COOKIE, expired.toString());
    }
}
