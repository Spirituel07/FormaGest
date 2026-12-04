package com.formagest.formagest.backend.config;

import com.formagest.formagest.backend.security.JwtCookieFilter;
import com.formagest.formagest.backend.security.UserDetailsServiceImpl;
import lombok.RequiredArgsConstructor;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;


import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.config.annotation.authentication.configuration.AuthenticationConfiguration;
import org.springframework.security.config.annotation.method.configuration.EnableMethodSecurity;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.UsernamePasswordAuthenticationFilter;
import org.springframework.security.web.csrf.CookieCsrfTokenRepository;
import org.springframework.security.web.csrf.CsrfTokenRequestAttributeHandler;
import org.springframework.web.cors.CorsConfiguration;
import org.springframework.web.cors.CorsConfigurationSource;
import org.springframework.web.cors.UrlBasedCorsConfigurationSource;

import java.util.List;

/**
 * Configuration Spring Security 7 (Spring Boot 4.1.2).
 *
 * Stratégie CSRF :
 *   - Routes MVC Thymeleaf (/auth/**, /dashboard, /formations...) → CSRF ACTIF
 *     (Thymeleaf injecte automatiquement le token dans chaque <form>)
 *   - Routes API (/api/**) → CSRF DÉSACTIVÉ (stateless JWT)
 *
 * Authentification : JWT stocké dans un cookie HTTP-only SameSite=Strict.
 */
@Configuration
@EnableWebSecurity
@EnableMethodSecurity
@RequiredArgsConstructor
public class SecurityConfig {

    private final JwtCookieFilter         jwtCookieFilter;
    private final UserDetailsServiceImpl  userDetailsService;

    @Bean
    public SecurityFilterChain filterChain(HttpSecurity http) throws Exception {
        return http
            // ── CSRF : actif pour MVC, désactivé pour /api/** ──────────
            .csrf(csrf -> {
                CookieCsrfTokenRepository repository =
                        CookieCsrfTokenRepository.withHttpOnlyFalse();

                CsrfTokenRequestAttributeHandler requestHandler =
                        new CsrfTokenRequestAttributeHandler();
                requestHandler.setCsrfRequestAttributeName(null);

                csrf
                    .csrfTokenRepository(repository)
                    .csrfTokenRequestHandler(requestHandler)
                    .ignoringRequestMatchers("/api/**");
            })
            .cors(cors -> cors.configurationSource(corsSource()))
            // ── Pas de session HTTP (JWT cookie) ───────────────────────
            .sessionManagement(s ->
                s.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
            // ── Autorisation des routes ─────────────────────────────────
            .authorizeHttpRequests(auth -> auth
                // Pages publiques (MVC)
                .requestMatchers("/auth/login", "/auth/logout").permitAll()
                // APIs publiques
                .requestMatchers("/api/v1/auth/**").permitAll()
                // Ressources statiques
                .requestMatchers("/css/**", "/js/**", "/images/**", "/favicon.ico", "/webjars/**").permitAll()
                // Actuator
                .requestMatchers("/actuator/health", "/actuator/info").permitAll()
                // Swagger UI
                .requestMatchers("/swagger-ui/**", "/v3/api-docs/**").permitAll()
                // Pages légales
                .requestMatchers("/legal/**").permitAll()
                // Gestion d'erreurs Spring Boot
                .requestMatchers("/error").permitAll()
                // Admin uniquement
                .requestMatchers("/api/v1/users/**").hasRole("ADMIN")
                // Tout le reste = authentifié
                .requestMatchers("/apprenant/**").hasRole("APPRENANT")
                .requestMatchers("/dashboard/**", "/formations/**", "/sessions/**", "/formateurs/**", "/participants/**", "/inscriptions/**", "/planning/**", "/presences/**", "/evaluations/**", "/statistiques/**").hasAnyRole("ADMIN", "FORMATEUR")
                .anyRequest().authenticated()
            )
            .userDetailsService(userDetailsService)
            .addFilterBefore(jwtCookieFilter, UsernamePasswordAuthenticationFilter.class)
            // ── Gestion des erreurs d'accès ─────────────────────────────
            .exceptionHandling(ex -> ex
                .authenticationEntryPoint((req, res, e) -> {
                    // API → JSON 401 / MVC → redirect login
                    if (req.getRequestURI().startsWith("/api/")) {
                        res.setContentType("application/json;charset=UTF-8");
                        res.setStatus(401);
                        res.getWriter().write(
                            "{\"status\":401,\"error\":\"Unauthorized\"," +
                            "\"message\":\"Non authentifié\",\"path\":\"" +
                            req.getRequestURI() + "\"}");
                    } else {
                        res.sendRedirect("/auth/login?expired=true");
                    }
                })
                .accessDeniedHandler((req, res, e) -> {
                    if (req.getRequestURI().startsWith("/api/")) {
                        res.setContentType("application/json;charset=UTF-8");
                        res.setStatus(403);
                        res.getWriter().write(
                            "{\"status\":403,\"error\":\"Forbidden\"," +
                            "\"message\":\"Accès refusé\",\"path\":\"" +
                            req.getRequestURI() + "\"}");
                    } else {
                        res.sendRedirect("/error");
                    }
                })
            )
            .build();
    }


    @Bean
    public PasswordEncoder passwordEncoder() {
        // 12 rounds = bon équilibre sécurité / performance
        return new BCryptPasswordEncoder(12);
    }

    @Bean
    public AuthenticationManager authenticationManager(
            AuthenticationConfiguration config) throws Exception {
        return config.getAuthenticationManager();
    }

    @Bean
    public CorsConfigurationSource corsSource() {
        CorsConfiguration config = new CorsConfiguration();
        config.setAllowedOrigins(List.of("http://localhost:8080"));
        config.setAllowedMethods(
                List.of("GET", "POST", "PUT", "PATCH", "DELETE", "OPTIONS"));
        config.setAllowedHeaders(List.of("*"));
        config.setAllowCredentials(true);
        config.setMaxAge(3600L);
        UrlBasedCorsConfigurationSource source = new UrlBasedCorsConfigurationSource();
        source.registerCorsConfiguration("/**", config);
        return source;
    }
}

