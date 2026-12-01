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
import org.springframework.web.cors.CorsConfiguration;
import org.springframework.web.cors.CorsConfigurationSource;
import org.springframework.web.cors.UrlBasedCorsConfigurationSource;

import java.util.List;

@Configuration
@EnableWebSecurity
@EnableMethodSecurity
@RequiredArgsConstructor
public class SecurityConfig {

    private final JwtCookieFilter jwtCookieFilter;
    private final UserDetailsServiceImpl userDetailsService;

    @Bean
    public SecurityFilterChain filterChain(HttpSecurity http) throws Exception {
        return http

            /*
             * ════════════════════════════════════════════════
             *  CSRF — IMPORTANT pour Spring Security 7 (Boot 4)
             *  CSRF est maintenant ACTIVÉ par défaut partout.
             *
             *  Notre stratégie :
             *  - Routes MVC (/auth/login, /dashboard...) → CSRF actif
             *    Thymeleaf injecte automatiquement le token dans les forms.
             *  - Routes API (/api/**) → CSRF désactivé
             *    Stateless JWT → pas besoin de CSRF.
             * ════════════════════════════════════════════════
             */
            .csrf(csrf -> csrf
                .csrfTokenRepository(CookieCsrfTokenRepository.withHttpOnlyFalse())
                .ignoringRequestMatchers("/api/**")  // ← désactive CSRF pour toutes les APIs
            )

            .cors(cors -> cors.configurationSource(corsConfigurationSource()))

            /*
             * Sessions STATELESS pour les routes API.
             * Les routes MVC Thymeleaf n'ont pas de session non plus
             * grâce au cookie JWT HTTP-only.
             */
            .sessionManagement(s -> s.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
            .authorizeHttpRequests(auth -> auth
                // ── Pages publiques (MVC) ──────────────────────
                .requestMatchers("/auth/login", "/auth/logout").permitAll()
                // ── APIs publiques ─────────────────────────────
                .requestMatchers("/api/v1/auth/**").permitAll()
                // ── Ressources statiques ───────────────────────
                .requestMatchers(
                    "/css/**", "/js/**", "/images/**",
                    "/favicon.ico", "/webjars/**"
                ).permitAll()
                // ── Monitoring & Docs ──────────────────────────
                .requestMatchers("/actuator/health", "/actuator/info").permitAll()
                .requestMatchers("/swagger-ui/**", "/v3/api-docs/**").permitAll()
                // ── Pages légales ──────────────────────────────
                .requestMatchers("/legal/**").permitAll()
                // ── Gestion erreurs ────────────────────────────
                .requestMatchers("/error").permitAll()
                // ── Lecture publique (si applicable) ───────────
                .requestMatchers(HttpMethod.GET, "/api/v1/formations/**").permitAll()
                // ── Admin uniquement ───────────────────────────
                .requestMatchers("/api/v1/users/**").hasRole("ADMIN")
                // ── Tout le reste = authentifié ────────────────
                .anyRequest().authenticated()
            )
            .userDetailsService(userDetailsService)
            .addFilterBefore(jwtCookieFilter, UsernamePasswordAuthenticationFilter.class)

            .exceptionHandling(ex -> ex.authenticationEntryPoint((req, res, e) -> {
                    if (req.getRequestURI().startsWith("/api/")) {
                        res.setContentType("application/json;charset=UTF-8");
                        res.setStatus(401);
                        res.getWriter().write(
                            "{\"status\":401,\"error\":\"Unauthorized\"," +
                            "\"message\":\"Non authentifié\"}");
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
                            "\"message\":\"Accès refusé\"}");
                    } else {
                        res.sendRedirect("/error");
                    }
                })
            )
            .build();
    }

    @Bean
    public PasswordEncoder passwordEncoder() {
        return new BCryptPasswordEncoder(12);
    }

    @Bean
    public AuthenticationManager authenticationManager(
            AuthenticationConfiguration config) throws Exception {
        return config.getAuthenticationManager();
    }

    @Bean
    public CorsConfigurationSource corsConfigurationSource() {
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