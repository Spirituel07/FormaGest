package com.formagest.formagest.backend.config;

import io.github.bucket4j.Bandwidth;
import io.github.bucket4j.Bucket;
import io.github.bucket4j.Refill;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;
import java.time.Duration;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Filtre anti-brute-force sur l'endpoint de login.
 * Limite : 5 tentatives par IP par minute.
 * Au-delà → HTTP 429 Too Many Requests.
 */
@Component
@Slf4j
public class RateLimitFilter extends OncePerRequestFilter {

    // Un bucket par adresse IP (nettoyage toutes les heures en prod via scheduled task)
    private final ConcurrentHashMap<String, Bucket> buckets = new ConcurrentHashMap<>();

    @Override
    protected void doFilterInternal(HttpServletRequest request,
                                    HttpServletResponse response,
                                    FilterChain chain)
            throws ServletException, IOException {

        // Appliquer le rate limit uniquement sur le login
        if (isLoginEndpoint(request)) {
            String ip     = extractClientIp(request);
            Bucket bucket = buckets.computeIfAbsent(ip, k -> createLoginBucket());

            if (!bucket.tryConsume(1)) {
                log.warn("[RateLimit] IP bloquée : {} — trop de tentatives de connexion", ip);
                response.setStatus(429);
                response.setContentType("application/json;charset=UTF-8");
                response.getWriter().write(
                    "{\"status\":429,\"error\":\"Too Many Requests\"," +
                    "\"message\":\"Trop de tentatives de connexion. Réessayez dans 1 minute.\"}");
                return;
            }
        }

        chain.doFilter(request, response);
    }

    /**
     * Crée un bucket pour le login : 5 jetons, rechargés à raison de 5/min.
     */
    private Bucket createLoginBucket() {
        Bandwidth limit = Bandwidth.classic(5, Refill.intervally(5, Duration.ofMinutes(1)));
        return Bucket.builder().addLimit(limit).build();
    }

    private boolean isLoginEndpoint(HttpServletRequest request) {
        return "POST".equalsIgnoreCase(request.getMethod())
            && (request.getRequestURI().equals("/auth/login")
            ||  request.getRequestURI().equals("/api/v1/auth/login"));
    }

    private String extractClientIp(HttpServletRequest request) {
        // Vérifier d'abord les headers de proxy (Nginx, Load Balancer)
        String forwarded = request.getHeader("X-Forwarded-For");
        if (forwarded != null && !forwarded.isBlank()) {
            return forwarded.split(",")[0].strip();
        }
        String realIp = request.getHeader("X-Real-IP");
        if (realIp != null && !realIp.isBlank()) {
            return realIp.strip();
        }
        return request.getRemoteAddr();
    }
}